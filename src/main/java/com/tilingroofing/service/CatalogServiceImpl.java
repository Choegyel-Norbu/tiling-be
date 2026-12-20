package com.tilingroofing.service;

import com.tilingroofing.api.dto.request.GalleryCategoryRequest;
import com.tilingroofing.api.dto.request.ServiceOfferingRequest;
import com.tilingroofing.api.dto.response.GalleryCategoryResponse;
import com.tilingroofing.api.dto.response.ServiceOfferingResponse;
import com.tilingroofing.common.exception.BusinessException;
import com.tilingroofing.common.exception.ConflictException;
import com.tilingroofing.common.exception.ResourceNotFoundException;
import com.tilingroofing.domain.entity.GalleryCategory;
import com.tilingroofing.domain.entity.ServiceOffering;
import com.tilingroofing.domain.repository.BookingRepository;
import com.tilingroofing.domain.repository.GalleryCategoryRepository;
import com.tilingroofing.domain.repository.GalleryItemRepository;
import com.tilingroofing.domain.repository.ServiceOfferingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

@Service
public class CatalogServiceImpl implements CatalogService {

    static final Set<String> SERVICE_ICONS = Set.of(
            "Grid3X3", "Droplets", "Layers", "Paintbrush", "Square", "Hammer", "Wrench", "Ruler",
            "Bath", "PaintRoller", "BrickWall", "House", "Sparkles", "ShowerHead", "Construction", "Drill");

    private static final int MAX_SLUG_LENGTH = 45;
    private static final Set<String> RESERVED_CATEGORY_SLUGS = Set.of("all", "video");

    private final ServiceOfferingRepository serviceRepository;
    private final GalleryCategoryRepository categoryRepository;
    private final GalleryItemRepository galleryItemRepository;
    private final BookingRepository bookingRepository;

    public CatalogServiceImpl(
            ServiceOfferingRepository serviceRepository,
            GalleryCategoryRepository categoryRepository,
            GalleryItemRepository galleryItemRepository,
            BookingRepository bookingRepository
    ) {
        this.serviceRepository = serviceRepository;
        this.categoryRepository = categoryRepository;
        this.galleryItemRepository = galleryItemRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceOfferingResponse> listServices(boolean publishedOnly) {
        List<ServiceOffering> services = publishedOnly
                ? serviceRepository.findByPublishedTrueOrderByDisplayOrderAscIdAsc()
                : serviceRepository.findAllByOrderByDisplayOrderAscIdAsc();
        return services.stream().map(ServiceOfferingResponse::from).toList();
    }

    @Override
    @Transactional
    public ServiceOfferingResponse createService(ServiceOfferingRequest request) {
        ServiceOffering service = new ServiceOffering();
        service.setSlug(uniqueSlug(request.title(), "service", serviceRepository::existsBySlug));
        applyService(service, request);
        return ServiceOfferingResponse.from(serviceRepository.save(service));
    }

    @Override
    @Transactional
    public ServiceOfferingResponse updateService(Long id, ServiceOfferingRequest request) {
        ServiceOffering service = serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service", "id", id));
        applyService(service, request);
        return ServiceOfferingResponse.from(serviceRepository.save(service));
    }

    @Override
    @Transactional
    public void deleteService(Long id) {
        ServiceOffering service = serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service", "id", id));
        if (bookingRepository.existsByServiceId(service.getSlug())) {
            throw new ConflictException("SERVICE_IN_USE",
                    "This service has bookings, so it cannot be deleted. Hide it from the website instead.");
        }
        serviceRepository.delete(service);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GalleryCategoryResponse> listGalleryCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAscIdAsc().stream()
                .map(GalleryCategoryResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public GalleryCategoryResponse createGalleryCategory(GalleryCategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("CATEGORY_EXISTS", "A category called " + name + " already exists");
        }
        GalleryCategory category = GalleryCategory.builder()
                .name(name)
                .slug(uniqueSlug(name, "category",
                        slug -> RESERVED_CATEGORY_SLUGS.contains(slug) || categoryRepository.existsBySlug(slug)))
                .displayOrder(request.displayOrder())
                .build();
        return GalleryCategoryResponse.from(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public GalleryCategoryResponse updateGalleryCategory(Long id, GalleryCategoryRequest request) {
        GalleryCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("GalleryCategory", "id", id));
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("CATEGORY_EXISTS", "A category called " + name + " already exists");
        }
        if (!category.getName().equals(name)) {
            galleryItemRepository.renameCategory(category.getName(), name);
            category.setName(name);
        }
        category.setDisplayOrder(request.displayOrder());
        return GalleryCategoryResponse.from(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public void deleteGalleryCategory(Long id) {
        GalleryCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("GalleryCategory", "id", id));
        if (galleryItemRepository.existsByCategory(category.getName())) {
            throw new ConflictException("CATEGORY_IN_USE",
                    "Gallery items still use " + category.getName() + ". Move them to another category first.");
        }
        categoryRepository.delete(category);
    }

    @Override
    @Transactional(readOnly = true)
    public String resolveGalleryCategory(String name) {
        return categoryRepository.findByNameIgnoreCase(name.trim())
                .map(GalleryCategory::getName)
                .orElseThrow(() -> new BusinessException("INVALID_CATEGORY", "Unknown gallery category: " + name));
    }

    private void applyService(ServiceOffering service, ServiceOfferingRequest request) {
        if (!SERVICE_ICONS.contains(request.icon())) {
            throw new BusinessException("INVALID_ICON", "Unknown icon: " + request.icon());
        }
        service.setTitle(request.title().trim());
        service.setSummary(blankToNull(request.summary()));
        service.setDescription(request.description().trim());
        service.setIcon(request.icon());
        service.setImageUrl(blankToNull(request.imageUrl()));
        service.setTimeframe(blankToNull(request.timeframe()));
        service.setIdealFor(cleanList(request.idealFor()));
        service.setMaterials(cleanList(request.materials()));
        service.setDisplayOrder(request.displayOrder());
        service.setPublished(request.published());
    }

    static String slugify(String text) {
        String ascii = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.toLowerCase(Locale.ROOT)
                .replace("&", " and ")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (slug.length() > MAX_SLUG_LENGTH) {
            slug = slug.substring(0, MAX_SLUG_LENGTH).replaceAll("-+$", "");
        }
        return slug;
    }

    private static String uniqueSlug(String text, String fallback, Predicate<String> taken) {
        String base = slugify(text);
        if (base.isEmpty()) {
            base = fallback;
        }
        String slug = base;
        for (int suffix = 2; taken.test(slug); suffix++) {
            slug = base + "-" + suffix;
        }
        return slug;
    }

    private static List<String> cleanList(List<String> values) {
        List<String> cleaned = new ArrayList<>();
        values.forEach(value -> {
            String trimmed = value.trim();
            if (!trimmed.isEmpty() && !cleaned.contains(trimmed)) {
                cleaned.add(trimmed);
            }
        });
        return cleaned;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
