package com.autocare.product.dto;

import com.autocare.product.model.VehicleFitment;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record VehicleFitmentDto(
        @NotBlank(message = "Vehicle brand is required")
        String brand,

        @NotBlank(message = "Vehicle model is required")
        String model,

        @Min(value = 1950, message = "Year must be 1950 or later")
        @Max(value = 2035, message = "Invalid year")
        Integer yearFrom,

        @Min(value = 1950, message = "Year must be 1950 or later")
        @Max(value = 2035, message = "Invalid year")
        Integer yearTo,

        String fuelType
) {
    public VehicleFitment toModel() {
        return new VehicleFitment(
                brand.trim(),
                model.trim(),
                yearFrom,
                yearTo,
                fuelType != null && !fuelType.isBlank() ? fuelType.trim() : "Any"
        );
    }

    public static VehicleFitmentDto from(VehicleFitment v) {
        return new VehicleFitmentDto(v.getBrand(), v.getModel(), v.getYearFrom(), v.getYearTo(), v.getFuelType());
    }
}
