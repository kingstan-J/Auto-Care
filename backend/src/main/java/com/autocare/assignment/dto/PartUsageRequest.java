package com.autocare.assignment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PartUsageRequest(
        @NotBlank(message = "Part name is required")
        @Size(max = 140, message = "Part name cannot exceed 140 characters")
        String partName,

        @Size(max = 60, message = "Part number cannot exceed 60 characters")
        String partNumber,

        @Min(value = 1, message = "Quantity must be at least 1")
        int quantity,

        @NotNull(message = "Unit cost is required")
        @DecimalMin(value = "0.0", message = "Unit cost cannot be negative")
        BigDecimal unitCost
) {
}
