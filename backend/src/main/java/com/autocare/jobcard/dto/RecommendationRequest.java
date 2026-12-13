package com.autocare.jobcard.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RecommendationRequest(
        @NotBlank(message = "Recommendation description is required")
        @Size(max = 400, message = "Description cannot exceed 400 characters")
        String description,

        @DecimalMin(value = "0.0", message = "Estimated cost cannot be negative")
        BigDecimal estimatedCost,

        boolean approved
) {
}
