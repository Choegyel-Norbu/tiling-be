package com.tilingroofing.api.dto.request;

import jakarta.validation.constraints.NotNull;

public record NotificationSettingsRequest(@NotNull Boolean emailEnabled) {
}
