package com.autocare.ai.valuation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PriceEstimateRequest(
        @NotBlank(message = "Brand is required")
        @Size(max = 60)
        String brand,

        @NotBlank(message = "Model is required")
        @Size(max = 80)
        String model,

        @NotNull(message = "Manufacturing year is required")
        @Min(value = 1980, message = "Year must be 1980 or later")
        @Max(value = 2030, message = "Enter a valid manufacturing year")
        Integer year,

        @NotNull(message = "Kilometres driven is required")
        @Min(value = 0, message = "Kilometres driven cannot be negative")
        Long kilometresDriven,

        @NotBlank(message = "Fuel type is required")
        String fuelType,

        @NotBlank(message = "Transmission is required")
        String transmission,

        @NotNull(message = "Ownership count is required")
        @Min(value = 1, message = "Ownership count must be at least 1")
        @Max(value = 10, message = "Ownership count cannot exceed 10")
        Integer ownershipCount,

        @NotBlank(message = "Condition grade is required")
        String condition,

        @NotBlank(message = "Location is required")
        @Size(max = 120)
        String location
) {
}
