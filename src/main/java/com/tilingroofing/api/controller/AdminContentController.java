package com.tilingroofing.api.controller;

import com.tilingroofing.api.dto.request.GalleryCategoryRequest;
import com.tilingroofing.api.dto.request.GalleryItemRequest;
import com.tilingroofing.api.dto.request.ServiceOfferingRequest;
import com.tilingroofing.api.dto.request.TeamMemberRequest;
import com.tilingroofing.api.dto.request.TestimonialRequest;
import com.tilingroofing.api.dto.request.TestimonialVisibilityRequest;
import com.tilingroofing.api.dto.response.ApiResponse;
import com.tilingroofing.api.dto.response.GalleryCategoryResponse;
import com.tilingroofing.api.dto.response.GalleryItemResponse;
import com.tilingroofing.api.dto.response.ServiceOfferingResponse;
import com.tilingroofing.api.dto.response.TeamMemberResponse;
import com.tilingroofing.api.dto.response.TestimonialResponse;
import com.tilingroofing.service.CatalogService;
import com.tilingroofing.service.ContentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/content")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin content", description = "Manage website content (admin only)")
public class AdminContentController {

    private final ContentService contentService;
    private final CatalogService catalogService;

    public AdminContentController(ContentService contentService, CatalogService catalogService) {
        this.contentService = contentService;
        this.catalogService = catalogService;
    }

    @GetMapping("/gallery")
    public ResponseEntity<ApiResponse<List<GalleryItemResponse>>> listGallery() {
        return ResponseEntity.ok(ApiResponse.success(contentService.listGallery(false)));
    }

    @PostMapping("/gallery")
    public ResponseEntity<ApiResponse<GalleryItemResponse>> createGalleryItem(@Valid @RequestBody GalleryItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(contentService.createGalleryItem(request)));
    }

    @PutMapping("/gallery/{id}")
    public ResponseEntity<ApiResponse<GalleryItemResponse>> updateGalleryItem(
            @PathVariable Long id, @Valid @RequestBody GalleryItemRequest request) {
        return ResponseEntity.ok(ApiResponse.success(contentService.updateGalleryItem(id, request)));
    }

    @DeleteMapping("/gallery/{id}")
    public ResponseEntity<Void> deleteGalleryItem(@PathVariable Long id) {
        contentService.deleteGalleryItem(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/team")
    public ResponseEntity<ApiResponse<List<TeamMemberResponse>>> listTeam() {
        return ResponseEntity.ok(ApiResponse.success(contentService.listTeam(false)));
    }

    @PostMapping("/team")
    public ResponseEntity<ApiResponse<TeamMemberResponse>> createTeamMember(@Valid @RequestBody TeamMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(contentService.createTeamMember(request)));
    }

    @PutMapping("/team/{id}")
    public ResponseEntity<ApiResponse<TeamMemberResponse>> updateTeamMember(
            @PathVariable Long id, @Valid @RequestBody TeamMemberRequest request) {
        return ResponseEntity.ok(ApiResponse.success(contentService.updateTeamMember(id, request)));
    }

    @DeleteMapping("/team/{id}")
    public ResponseEntity<Void> deleteTeamMember(@PathVariable Long id) {
        contentService.deleteTeamMember(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/testimonials")
    public ResponseEntity<ApiResponse<List<TestimonialResponse>>> listTestimonials() {
        return ResponseEntity.ok(ApiResponse.success(contentService.listTestimonials(false)));
    }

    @PostMapping("/testimonials")
    public ResponseEntity<ApiResponse<TestimonialResponse>> createTestimonial(@Valid @RequestBody TestimonialRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(contentService.createTestimonial(request)));
    }

    @PatchMapping("/testimonials/{id}/published")
    public ResponseEntity<ApiResponse<TestimonialResponse>> setTestimonialPublished(
            @PathVariable Long id, @Valid @RequestBody TestimonialVisibilityRequest request) {
        return ResponseEntity.ok(ApiResponse.success(contentService.setTestimonialPublished(id, request.published())));
    }

    @DeleteMapping("/testimonials/{id}")
    public ResponseEntity<Void> deleteTestimonial(@PathVariable Long id) {
        contentService.deleteTestimonial(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<Map<String, String>>> getSettings() {
        return ResponseEntity.ok(ApiResponse.success(contentService.getSettings()));
    }

    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<Map<String, String>>> updateSettings(@RequestBody Map<String, String> settings) {
        return ResponseEntity.ok(ApiResponse.success(contentService.updateSettings(settings)));
    }

    @PostMapping(value = "/uploads", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, String>>> upload(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(Map.of("url", contentService.uploadMedia(file))));
    }

    @GetMapping("/services")
    public ResponseEntity<ApiResponse<List<ServiceOfferingResponse>>> listServices() {
        return ResponseEntity.ok(ApiResponse.success(catalogService.listServices(false)));
    }

    @PostMapping("/services")
    public ResponseEntity<ApiResponse<ServiceOfferingResponse>> createService(@Valid @RequestBody ServiceOfferingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(catalogService.createService(request)));
    }

    @PutMapping("/services/{id}")
    public ResponseEntity<ApiResponse<ServiceOfferingResponse>> updateService(
            @PathVariable Long id, @Valid @RequestBody ServiceOfferingRequest request) {
        return ResponseEntity.ok(ApiResponse.success(catalogService.updateService(id, request)));
    }

    @DeleteMapping("/services/{id}")
    public ResponseEntity<Void> deleteService(@PathVariable Long id) {
        catalogService.deleteService(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/gallery-categories")
    public ResponseEntity<ApiResponse<List<GalleryCategoryResponse>>> listGalleryCategories() {
        return ResponseEntity.ok(ApiResponse.success(catalogService.listGalleryCategories()));
    }

    @PostMapping("/gallery-categories")
    public ResponseEntity<ApiResponse<GalleryCategoryResponse>> createGalleryCategory(@Valid @RequestBody GalleryCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(catalogService.createGalleryCategory(request)));
    }

    @PutMapping("/gallery-categories/{id}")
    public ResponseEntity<ApiResponse<GalleryCategoryResponse>> updateGalleryCategory(
            @PathVariable Long id, @Valid @RequestBody GalleryCategoryRequest request) {
        return ResponseEntity.ok(ApiResponse.success(catalogService.updateGalleryCategory(id, request)));
    }

    @DeleteMapping("/gallery-categories/{id}")
    public ResponseEntity<Void> deleteGalleryCategory(@PathVariable Long id) {
        catalogService.deleteGalleryCategory(id);
        return ResponseEntity.noContent().build();
    }
}
