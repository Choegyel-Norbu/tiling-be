package com.tilingroofing.service;

import com.tilingroofing.api.dto.request.GalleryItemRequest;
import com.tilingroofing.api.dto.request.TeamMemberRequest;
import com.tilingroofing.api.dto.request.ReviewSubmissionRequest;
import com.tilingroofing.api.dto.request.ContentUrls;
import com.tilingroofing.api.dto.request.TestimonialRequest;
import com.tilingroofing.api.dto.response.GalleryItemResponse;
import com.tilingroofing.api.dto.response.TeamMemberResponse;
import com.tilingroofing.api.dto.response.TestimonialResponse;
import com.tilingroofing.api.dto.response.UploadThingUploadResponse;
import com.tilingroofing.common.exception.BusinessException;
import com.tilingroofing.common.exception.ConflictException;
import com.tilingroofing.common.exception.FileStorageException;
import com.tilingroofing.common.exception.InvalidFileException;
import com.tilingroofing.common.exception.ResourceNotFoundException;
import com.tilingroofing.domain.entity.GalleryItem;
import com.tilingroofing.domain.entity.SiteSetting;
import com.tilingroofing.domain.entity.TeamMember;
import com.tilingroofing.domain.entity.Testimonial;
import com.tilingroofing.domain.entity.User;
import com.tilingroofing.domain.repository.GalleryItemRepository;
import com.tilingroofing.domain.repository.SiteSettingRepository;
import com.tilingroofing.domain.repository.TeamMemberRepository;
import com.tilingroofing.domain.repository.TestimonialRepository;
import com.tilingroofing.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ContentServiceImpl implements ContentService {

    static final List<String> SETTING_KEYS = List.of(
            "phone", "email", "address", "licence_number", "abn",
            "hours_weekdays", "hours_saturday", "hours_sunday",
            "facebook_url", "instagram_url", "tiktok_url", "youtube_url");

    private static final Set<String> LINK_SETTING_KEYS = Set.of("facebook_url", "instagram_url", "tiktok_url", "youtube_url");
    private static final int MAX_SETTING_LENGTH = 500;
    private static final long MAX_UPLOAD_BYTES = 50L * 1024 * 1024;
    private static final Set<String> ALLOWED_UPLOAD_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif",
            "video/mp4", "video/webm", "video/quicktime");

    private final GalleryItemRepository galleryItemRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TestimonialRepository testimonialRepository;
    private final SiteSettingRepository siteSettingRepository;
    private final UploadThingScriptService uploadThingScriptService;
    private final CatalogService catalogService;
    private final UserRepository userRepository;

    public ContentServiceImpl(
            GalleryItemRepository galleryItemRepository,
            TeamMemberRepository teamMemberRepository,
            TestimonialRepository testimonialRepository,
            SiteSettingRepository siteSettingRepository,
            UploadThingScriptService uploadThingScriptService,
            CatalogService catalogService,
            UserRepository userRepository
    ) {
        this.galleryItemRepository = galleryItemRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.testimonialRepository = testimonialRepository;
        this.siteSettingRepository = siteSettingRepository;
        this.uploadThingScriptService = uploadThingScriptService;
        this.catalogService = catalogService;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GalleryItemResponse> listGallery(boolean publishedOnly) {
        List<GalleryItem> items = publishedOnly
                ? galleryItemRepository.findByPublishedTrueOrderByDisplayOrderAscIdAsc()
                : galleryItemRepository.findAllByOrderByDisplayOrderAscIdAsc();
        return items.stream().map(GalleryItemResponse::from).toList();
    }

    @Override
    @Transactional
    public GalleryItemResponse createGalleryItem(GalleryItemRequest request) {
        GalleryItem item = new GalleryItem();
        applyGallery(item, request);
        return GalleryItemResponse.from(galleryItemRepository.save(item));
    }

    @Override
    @Transactional
    public GalleryItemResponse updateGalleryItem(Long id, GalleryItemRequest request) {
        GalleryItem item = galleryItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("GalleryItem", "id", id));
        applyGallery(item, request);
        return GalleryItemResponse.from(galleryItemRepository.save(item));
    }

    @Override
    @Transactional
    public void deleteGalleryItem(Long id) {
        if (!galleryItemRepository.existsById(id)) {
            throw new ResourceNotFoundException("GalleryItem", "id", id);
        }
        galleryItemRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamMemberResponse> listTeam(boolean publishedOnly) {
        List<TeamMember> members = publishedOnly
                ? teamMemberRepository.findByPublishedTrueOrderByDisplayOrderAscIdAsc()
                : teamMemberRepository.findAllByOrderByDisplayOrderAscIdAsc();
        return members.stream().map(TeamMemberResponse::from).toList();
    }

    @Override
    @Transactional
    public TeamMemberResponse createTeamMember(TeamMemberRequest request) {
        TeamMember member = new TeamMember();
        applyTeam(member, request);
        return TeamMemberResponse.from(teamMemberRepository.save(member));
    }

    @Override
    @Transactional
    public TeamMemberResponse updateTeamMember(Long id, TeamMemberRequest request) {
        TeamMember member = teamMemberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TeamMember", "id", id));
        applyTeam(member, request);
        return TeamMemberResponse.from(teamMemberRepository.save(member));
    }

    @Override
    @Transactional
    public void deleteTeamMember(Long id) {
        if (!teamMemberRepository.existsById(id)) {
            throw new ResourceNotFoundException("TeamMember", "id", id);
        }
        teamMemberRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TestimonialResponse> listTestimonials(boolean publishedOnly) {
        List<Testimonial> testimonials = publishedOnly
                ? testimonialRepository.findByPublishedTrueOrderByDisplayOrderAscIdAsc()
                : testimonialRepository.findAllByOrderByDisplayOrderAscIdAsc();
        return testimonials.stream().map(TestimonialResponse::from).toList();
    }

    @Override
    @Transactional
    public TestimonialResponse createTestimonial(TestimonialRequest request) {
        Testimonial testimonial = new Testimonial();
        applyTestimonial(testimonial, request);
        return TestimonialResponse.from(testimonialRepository.save(testimonial));
    }

    @Override
    @Transactional
    public TestimonialResponse setTestimonialPublished(Long id, boolean published) {
        Testimonial testimonial = testimonialRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Testimonial", "id", id));
        testimonial.setPublished(published);
        return TestimonialResponse.from(testimonialRepository.save(testimonial));
    }

    @Override
    @Transactional
    public void deleteTestimonial(Long id) {
        if (!testimonialRepository.existsById(id)) {
            throw new ResourceNotFoundException("Testimonial", "id", id);
        }
        testimonialRepository.deleteById(id);
    }

    @Override
    @Transactional
    public void submitReview(ReviewSubmissionRequest request, Long userId) {
        if (testimonialRepository.existsByUserId(userId)) {
            throw new ConflictException("REVIEW_EXISTS", "You have already left a review. You can edit it instead.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        int nextOrder = testimonialRepository.findTopByOrderByDisplayOrderDesc()
                .map(last -> last.getDisplayOrder() + 1)
                .orElse(0);
        Testimonial testimonial = Testimonial.builder()
                .user(user)
                .displayOrder(nextOrder)
                .build();
        applyReview(testimonial, request, user);
        testimonialRepository.save(testimonial);
    }

    @Override
    @Transactional(readOnly = true)
    public TestimonialResponse getMyReview(Long userId) {
        return testimonialRepository.findByUserId(userId).map(TestimonialResponse::from).orElse(null);
    }

    @Override
    @Transactional
    public TestimonialResponse updateMyReview(ReviewSubmissionRequest request, Long userId) {
        Testimonial testimonial = testimonialRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "userId", userId));
        applyReview(testimonial, request, testimonial.getUser());
        return TestimonialResponse.from(testimonialRepository.save(testimonial));
    }

    private void applyReview(Testimonial testimonial, ReviewSubmissionRequest request, User user) {
        testimonial.setAuthorName(request.authorName().trim());
        testimonial.setLocation(blankToNull(request.location()));
        testimonial.setQuote(request.quote().trim());
        testimonial.setRating(request.rating());
        testimonial.setPhotoUrl(googlePhotoOf(user));
        testimonial.setPublished(false);
    }

    private static String googlePhotoOf(User user) {
        String picture = blankToNull(user.getPicture());
        return picture != null && picture.matches(ContentUrls.PATTERN) ? picture : null;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> getSettings() {
        Map<String, String> stored = new LinkedHashMap<>();
        siteSettingRepository.findAll().forEach(s -> stored.put(s.getKey(), s.getValue()));
        Map<String, String> settings = new LinkedHashMap<>();
        SETTING_KEYS.forEach(key -> settings.put(key, stored.getOrDefault(key, "")));
        return settings;
    }

    @Override
    @Transactional
    public Map<String, String> updateSettings(Map<String, String> settings) {
        settings.forEach(this::validateSetting);
        settings.forEach((key, value) -> siteSettingRepository.save(
                SiteSetting.builder().key(key).value(value == null ? "" : value.trim()).build()));
        return getSettings();
    }

    @Override
    public String uploadMedia(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("File is empty");
        }
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw new InvalidFileException("File exceeds the 50MB limit");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_UPLOAD_TYPES.contains(contentType)) {
            throw new InvalidFileException("Only JPEG, PNG, WebP, GIF images and MP4, WebM, MOV videos are allowed");
        }

        UploadThingUploadResponse response = uploadThingScriptService.uploadFile(file, "content", contentType);
        if (response == null || !response.isSuccess()) {
            throw new FileStorageException("Upload failed: " + (response != null ? response.getError() : "no response"));
        }
        if (response.getUrl() != null && !response.getUrl().isBlank()) {
            return response.getUrl();
        }
        if (response.getFileKey() == null || response.getFileKey().isBlank()) {
            throw new FileStorageException("Upload succeeded but no file key was returned");
        }
        return "https://utfs.io/f/" + response.getFileKey();
    }

    private void validateSetting(String key, String value) {
        if (!SETTING_KEYS.contains(key)) {
            throw new BusinessException("UNKNOWN_SETTING", "Unknown setting: " + key);
        }
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.length() > MAX_SETTING_LENGTH) {
            throw new BusinessException("SETTING_TOO_LONG", key + " must be at most " + MAX_SETTING_LENGTH + " characters");
        }
        if (LINK_SETTING_KEYS.contains(key) && !trimmed.isEmpty() && !trimmed.matches("^https://\\S+$")) {
            throw new BusinessException("INVALID_LINK", key + " must be an https:// link");
        }
    }

    private void applyGallery(GalleryItem item, GalleryItemRequest request) {
        item.setTitle(request.title().trim());
        item.setCategory(catalogService.resolveGalleryCategory(request.category()));
        item.setDescription(blankToNull(request.description()));
        item.setImageUrl(request.imageUrl().trim());
        item.setVideoUrl(blankToNull(request.videoUrl()));
        item.setVideoLength(blankToNull(request.videoLength()));
        item.setWidth(request.width());
        item.setHeight(request.height());
        item.setDisplayOrder(request.displayOrder());
        item.setPublished(request.published());
    }

    private void applyTeam(TeamMember member, TeamMemberRequest request) {
        member.setName(request.name().trim());
        member.setRole(request.role().trim());
        member.setBio(blankToNull(request.bio()));
        member.setPhotoUrl(request.photoUrl().trim());
        member.setDisplayOrder(request.displayOrder());
        member.setPublished(request.published());
    }

    private void applyTestimonial(Testimonial testimonial, TestimonialRequest request) {
        testimonial.setAuthorName(request.authorName().trim());
        testimonial.setLocation(blankToNull(request.location()));
        testimonial.setQuote(request.quote().trim());
        testimonial.setRating(request.rating());
        testimonial.setPhotoUrl(blankToNull(request.photoUrl()));
        testimonial.setDisplayOrder(request.displayOrder());
        testimonial.setPublished(request.published());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
