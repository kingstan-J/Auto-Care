package com.autocare.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TaskPhotoRequest(
        @NotBlank(message = "Photo type is required")
        @Pattern(regexp = "BEFORE|AFTER", message = "Photo type must be BEFORE or AFTER")
        String photoType,

        @NotBlank(message = "Photo URL is required")
        @Size(max = 500, message = "Photo URL cannot exceed 500 characters")
        String url
) {
}
