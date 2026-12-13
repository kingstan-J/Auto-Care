package com.autocare.mechanic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateMechanicSelfRequest(
        @NotBlank(message = "Phone number is required")
        @Size(min = 7, max = 25, message = "Phone number must be between 7 and 25 characters")
        String phone,

        @Size(max = 500, message = "Bio cannot exceed 500 characters")
        String bio,

        boolean available
) {
}
