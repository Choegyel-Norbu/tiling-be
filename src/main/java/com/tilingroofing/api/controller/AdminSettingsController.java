package com.tilingroofing.api.controller;

import com.tilingroofing.api.dto.request.NotificationSettingsRequest;
import com.tilingroofing.api.dto.response.ApiResponse;
import com.tilingroofing.api.dto.response.NotificationSettingsResponse;
import com.tilingroofing.service.NotificationSettingsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/settings")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin settings", description = "System settings (admin only)")
public class AdminSettingsController {

    private final NotificationSettingsService notificationSettingsService;

    public AdminSettingsController(NotificationSettingsService notificationSettingsService) {
        this.notificationSettingsService = notificationSettingsService;
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<NotificationSettingsResponse>> getNotifications() {
        return ResponseEntity.ok(ApiResponse.success(
                new NotificationSettingsResponse(notificationSettingsService.isEmailEnabled())));
    }

    @PutMapping("/notifications")
    public ResponseEntity<ApiResponse<NotificationSettingsResponse>> updateNotifications(
            @Valid @RequestBody NotificationSettingsRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                new NotificationSettingsResponse(notificationSettingsService.setEmailEnabled(request.emailEnabled()))));
    }
}
