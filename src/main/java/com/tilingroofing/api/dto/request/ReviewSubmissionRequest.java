package com.tilingroofing.api.dto.request;

import jakarta.validation.constraints.*;

public record ReviewSubmissionRequest(
        @NotBlank @Size(max = 120) String authorName,
        @Size(max = 120) String location,
        @NotBlank @Size(max = 1000) String quote,
        @NotNull @Min(1) @Max(5) Integer rating
) {
}
