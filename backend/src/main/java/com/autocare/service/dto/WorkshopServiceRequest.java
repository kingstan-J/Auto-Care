package com.autocare.service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record WorkshopServiceRequest(
        @NotBlank(message = "Department is required")
        String departmentId,

        @NotBlank(message = "Service name is required")
        @Size(min = 2, max = 120, message = "Service name must be between 2 and 120 characters")
        String name,

        @NotBlank(message = "Service description is required")
        @Size(max = 800, message = "Description cannot exceed 800 characters")
        String description,

        @NotNull(message = "Base price is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Base price must be greater than zero")
        BigDecimal basePrice,

        @Min(value = 15, message = "Estimated duration must be at least 15 minutes")
        int estimatedDurationMinutes,

        @Size(max = 500, message = "Image URL cannot exceed 500 characters")
        String imageUrl,

        Boolean active
) {
}
