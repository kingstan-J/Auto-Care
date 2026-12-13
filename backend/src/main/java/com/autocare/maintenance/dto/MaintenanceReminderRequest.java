package com.autocare.maintenance.dto;

import com.autocare.maintenance.model.MaintenanceType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record MaintenanceReminderRequest(
        @NotBlank(message = "Vehicle ID is required")
        String vehicleId,

        @NotNull(message = "Maintenance category is required")
        MaintenanceType type,

        @Size(max = 120)
        String title,

        @Min(value = 0)
        Long lastServiceOdometerKm,

        @NotNull(message = "Mileage interval (km) is required")
        @Min(value = 500, message = "Mileage interval must be at least 500 km")
        Integer intervalKm,

        LocalDate lastServiceDate,

        @NotNull(message = "Time interval (days) is required")
        @Min(value = 7, message = "Time interval must be at least 7 days")
        Integer intervalDays,

        Boolean active,

        @Size(max = 300)
        String notes
) {
}
