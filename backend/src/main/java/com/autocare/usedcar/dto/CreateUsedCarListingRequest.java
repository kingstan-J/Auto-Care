package com.autocare.usedcar.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record CreateUsedCarListingRequest(
        @Size(max = 140, message = "Title cannot exceed 140 characters")
        String title,

        @NotBlank(message = "Brand is required")
        @Size(max = 60)
        String brand,

        @NotBlank(message = "Model is required")
        @Size(max = 60)
        String model,

        @Size(max = 60)
        String variant,

        @Min(value = 1970, message = "Manufacturing year must be 1970 or later")
        @Max(value = 2030, message = "Invalid manufacturing year")
        int manufacturingYear,

        @Min(value = 0, message = "Kilometres driven cannot be negative")
        long kilometresDriven,

        @NotBlank(message = "Fuel type is required")
        String fuelType,

        @NotBlank(message = "Transmission is required")
        String transmission,

        @Min(value = 1, message = "Ownership count must be at least 1")
        @Max(value = 10, message = "Ownership count cannot exceed 10")
        int ownershipCount,

        @NotNull(message = "Expected price is required")
        @DecimalMin(value = "100.00", message = "Expected price must be at least 100")
        BigDecimal expectedPrice,

        @NotBlank(message = "Location is required")
        @Size(max = 100)
        String location,

        @Size(max = 200)
        String insuranceDetails,

        @NotBlank(message = "Vehicle registration details are required")
        @Size(max = 80)
        String registrationDetails,

        @Size(max = 40)
        String color,

        @NotBlank(message = "Vehicle description is required")
        @Size(min = 15, max = 3000, message = "Description must be between 15 and 3000 characters")
        String description,

        List<String> images
) {
}
