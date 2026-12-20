package com.tilingroofing.api.dto.request;

import jakarta.validation.constraints.*;

import java.util.List;

public record ServiceOfferingRequest(
        @NotBlank @Size(max = 100) String title,
        @Size(max = 300) String summary,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Size(max = 30) String icon,
        @Pattern(regexp = ContentUrls.OPTIONAL_PATTERN, message = ContentUrls.MESSAGE) String imageUrl,
        @Size(max = 50) String timeframe,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 100) String> idealFor,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 100) String> materials,
        @NotNull @PositiveOrZero Integer displayOrder,
        @NotNull Boolean published
) {
}
