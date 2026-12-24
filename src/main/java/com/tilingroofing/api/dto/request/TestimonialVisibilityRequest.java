package com.tilingroofing.api.dto.request;

import jakarta.validation.constraints.NotNull;

public record TestimonialVisibilityRequest(@NotNull Boolean published) {
}
