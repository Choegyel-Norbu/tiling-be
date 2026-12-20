package com.tilingroofing.api.dto.request;

import jakarta.validation.constraints.*;

public record GalleryItemRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 50) String category,
        @Size(max = 2000) String description,
        @NotBlank @Pattern(regexp = ContentUrls.PATTERN, message = ContentUrls.MESSAGE) String imageUrl,
        @Pattern(regexp = ContentUrls.OPTIONAL_PATTERN, message = ContentUrls.MESSAGE) String videoUrl,
        @Size(max = 20) String videoLength,
        @NotNull @Positive Integer width,
        @NotNull @Positive Integer height,
        @NotNull @PositiveOrZero Integer displayOrder,
        @NotNull Boolean published
) {
}
