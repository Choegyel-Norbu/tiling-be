package com.tilingroofing.api.controller;

import com.tilingroofing.api.dto.response.ApiResponse;
import com.tilingroofing.api.dto.response.GalleryCategoryResponse;
import com.tilingroofing.api.dto.response.GalleryItemResponse;
import com.tilingroofing.api.dto.response.ServiceOfferingResponse;
import com.tilingroofing.api.dto.response.TeamMemberResponse;
import com.tilingroofing.api.dto.response.TestimonialResponse;
import com.tilingroofing.service.CatalogService;
import com.tilingroofing.service.ContentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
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
