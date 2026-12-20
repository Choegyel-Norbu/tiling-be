package com.tilingroofing.api.dto.request;

import jakarta.validation.constraints.*;

public record TestimonialRequest(
        @NotBlank @Size(max = 120) String authorName,
        @Size(max = 120) String location,
        @NotBlank @Size(max = 1000) String quote,
        @NotNull @Min(1) @Max(5) Integer rating,
        @Pattern(regexp = ContentUrls.OPTIONAL_PATTERN, message = ContentUrls.MESSAGE) String photoUrl,
        @NotNull @PositiveOrZero Integer displayOrder,
        @NotNull Boolean published
) {
}
