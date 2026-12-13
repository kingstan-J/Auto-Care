package com.autocare.fuel.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateFuelLogRequest(
        @NotBlank(message = "Vehicle ID is required")
        String vehicleId,

        @NotNull(message = "Previous odometer reading is required")
        @Min(value = 0, message = "Previous odometer cannot be negative")
        Long previousOdometerKm,

        @NotNull(message = "Current odometer reading is required")
        @Min(value = 1, message = "Current odometer must be positive")
        Long currentOdometerKm,

        @NotNull(message = "Fuel quantity is required")
        @DecimalMin(value = "0.1", message = "Fuel quantity must be greater than 0")
        BigDecimal fuelQuantityLitres,

        @DecimalMin(value = "0.0", message = "Fuel price cannot be negative")
        BigDecimal fuelPricePerLitre,

        @DecimalMin(value = "0.0", message = "Fuel expense cannot be negative")
        BigDecimal fuelExpense,

        LocalDate fuelDate,

        @Size(max = 250)
        String notes
) {
}
