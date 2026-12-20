package com.tilingroofing.api.dto.request;

import jakarta.validation.constraints.*;

public record TeamMemberRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 120) String role,
        @Size(max = 1000) String bio,
        @NotBlank @Pattern(regexp = ContentUrls.PATTERN, message = ContentUrls.MESSAGE) String photoUrl,
        @NotNull @PositiveOrZero Integer displayOrder,
        @NotNull Boolean published
) {
}
