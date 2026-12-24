package com.tilingroofing.service;

import com.tilingroofing.api.dto.request.GalleryItemRequest;
import com.tilingroofing.api.dto.request.TeamMemberRequest;
import com.tilingroofing.api.dto.request.ReviewSubmissionRequest;
import com.tilingroofing.api.dto.request.TestimonialRequest;
import com.tilingroofing.api.dto.response.GalleryItemResponse;
import com.tilingroofing.api.dto.response.TeamMemberResponse;
import com.tilingroofing.api.dto.response.TestimonialResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface ContentService {

    List<GalleryItemResponse> listGallery(boolean publishedOnly);

    GalleryItemResponse createGalleryItem(GalleryItemRequest request);

    GalleryItemResponse updateGalleryItem(Long id, GalleryItemRequest request);

    void deleteGalleryItem(Long id);

    List<TeamMemberResponse> listTeam(boolean publishedOnly);

    TeamMemberResponse createTeamMember(TeamMemberRequest request);

    TeamMemberResponse updateTeamMember(Long id, TeamMemberRequest request);

    void deleteTeamMember(Long id);

    List<TestimonialResponse> listTestimonials(boolean publishedOnly);

    TestimonialResponse createTestimonial(TestimonialRequest request);

    TestimonialResponse setTestimonialPublished(Long id, boolean published);

    void deleteTestimonial(Long id);

    void submitReview(ReviewSubmissionRequest request, Long userId);

    TestimonialResponse getMyReview(Long userId);

    TestimonialResponse updateMyReview(ReviewSubmissionRequest request, Long userId);

    Map<String, String> getSettings();

    Map<String, String> updateSettings(Map<String, String> settings);

    String uploadMedia(MultipartFile file);
}
