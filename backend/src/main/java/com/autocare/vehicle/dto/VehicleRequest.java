package com.autocare.vehicle.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VehicleRequest(
        @NotBlank(message = "Brand is required")
        @Size(max = 60, message = "Brand cannot exceed 60 characters")
        String brand,

        @NotBlank(message = "Model is required")
        @Size(max = 80, message = "Model cannot exceed 80 characters")
        String model,

        @Min(value = 1950, message = "Manufacturing year must be 1950 or later")
        @Max(value = 2030, message = "Manufacturing year is invalid")
        int manufacturingYear,

        @NotBlank(message = "Registration number is required")
        @Size(min = 3, max = 30, message = "Registration number must be between 3 and 30 characters")
        String registrationNumber,

        @NotBlank(message = "Fuel type is required")
        @Size(max = 40, message = "Fuel type cannot exceed 40 characters")
        String fuelType,

        @NotBlank(message = "Transmission type is required")
        @Size(max = 40, message = "Transmission type cannot exceed 40 characters")
        String transmissionType,

        @Min(value = 0, message = "Kilometres driven cannot be negative")
        long kilometresDriven,

        @Size(max = 40, message = "Color cannot exceed 40 characters")
        String color,

        @Size(max = 500, message = "Notes cannot exceed 500 characters")
        String notes
) {
}
