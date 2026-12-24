package com.tilingroofing.api.controller;

import com.tilingroofing.api.dto.request.ReviewSubmissionRequest;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/content")
@Tag(name = "Content", description = "Published website content")
public class ContentController {

    private final ContentService contentService;
    private final CatalogService catalogService;

    public ContentController(ContentService contentService, CatalogService catalogService) {
        this.contentService = contentService;
        this.catalogService = catalogService;
    }

    @GetMapping("/gallery")
    public ResponseEntity<ApiResponse<List<GalleryItemResponse>>> gallery() {
        return ResponseEntity.ok(ApiResponse.success(contentService.listGallery(true)));
    }

    @GetMapping("/team")
    public ResponseEntity<ApiResponse<List<TeamMemberResponse>>> team() {
        return ResponseEntity.ok(ApiResponse.success(contentService.listTeam(true)));
    }

    @GetMapping("/testimonials")
    public ResponseEntity<ApiResponse<List<TestimonialResponse>>> testimonials() {
        return ResponseEntity.ok(ApiResponse.success(contentService.listTestimonials(true)));
    }

    @PostMapping("/reviews")
    public ResponseEntity<ApiResponse<Void>> submitReview(
            @Valid @RequestBody ReviewSubmissionRequest request, Authentication authentication) {
        contentService.submitReview(request, Long.parseLong(authentication.getName()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(null, "Thank you! Your review will appear once it has been approved."));
    }

    @GetMapping("/reviews/mine")
    public ResponseEntity<ApiResponse<TestimonialResponse>> myReview(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(contentService.getMyReview(Long.parseLong(authentication.getName()))));
    }

    @PutMapping("/reviews/mine")
    public ResponseEntity<ApiResponse<TestimonialResponse>> updateMyReview(
            @Valid @RequestBody ReviewSubmissionRequest request, Authentication authentication) {
        TestimonialResponse review = contentService.updateMyReview(request, Long.parseLong(authentication.getName()));
        return ResponseEntity.ok(ApiResponse.success(review, "Your review has been updated and will appear once it has been approved."));
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<Map<String, String>>> settings() {
        return ResponseEntity.ok(ApiResponse.success(contentService.getSettings()));
    }

    @GetMapping("/services")
    public ResponseEntity<ApiResponse<List<ServiceOfferingResponse>>> services() {
        return ResponseEntity.ok(ApiResponse.success(catalogService.listServices(true)));
    }

    @GetMapping("/gallery-categories")
    public ResponseEntity<ApiResponse<List<GalleryCategoryResponse>>> galleryCategories() {
        return ResponseEntity.ok(ApiResponse.success(catalogService.listGalleryCategories()));
    }
}
