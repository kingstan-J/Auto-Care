package com.autocare.maintenance.dto;

import com.autocare.maintenance.model.MaintenanceReminder;
import com.autocare.maintenance.model.MaintenanceType;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record MaintenanceReminderResponse(
        String id,
        String vehicleId,
        String vehicleSummary,
        String registrationNumber,
        MaintenanceType type,
        String title,
        long currentVehicleOdometerKm,
        long lastServiceOdometerKm,
        int intervalKm,
        long nextDueOdometerKm,
        long kmRemaining,
        LocalDate lastServiceDate,
        int intervalDays,
        LocalDate nextDueDate,
        long daysRemaining,
        String dueStatus,
        boolean active,
        String notes
) {
    public static MaintenanceReminderResponse from(MaintenanceReminder item, long currentVehicleKm) {
        LocalDate today = LocalDate.now();
        long kmRem = item.getNextDueOdometerKm() - currentVehicleKm;
        long daysRem = item.getNextDueDate() != null ? ChronoUnit.DAYS.between(today, item.getNextDueDate()) : 999L;

        String status;
        if (!item.isActive()) {
            status = "PAUSED";
        } else if (kmRem <= 0 || daysRem <= 0) {
            status = "OVERDUE";
        } else if (kmRem <= 1000 || daysRem <= 14) {
            status = "DUE_SOON";
        } else {
            status = "UPCOMING";
        }

        return new MaintenanceReminderResponse(
                item.getId(),
                item.getVehicleId(),
                item.getVehicleSummary(),
                item.getRegistrationNumber(),
                item.getType(),
                item.getTitle(),
                currentVehicleKm,
                item.getLastServiceOdometerKm(),
                item.getIntervalKm(),
                item.getNextDueOdometerKm(),
                kmRem,
                item.getLastServiceDate(),
                item.getIntervalDays(),
                item.getNextDueDate(),
                daysRem,
                status,
                item.isActive(),
                item.getNotes()
        );
    }
}
