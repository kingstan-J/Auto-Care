package com.autocare.fuel.dto;

import com.autocare.fuel.model.FuelLog;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record FuelLogResponse(
        String id,
        String vehicleId,
        String vehicleSummary,
        String registrationNumber,
        long previousOdometerKm,
        long currentOdometerKm,
        long distanceTravelledKm,
        BigDecimal fuelQuantityLitres,
        BigDecimal fuelPricePerLitre,
        BigDecimal totalFuelExpense,
        BigDecimal mileageKmPerLitre,
        BigDecimal expensePerKm,
        LocalDate fuelDate,
        String notes,
        Instant createdAt
) {
    public static FuelLogResponse from(FuelLog item) {
        return new FuelLogResponse(
                item.getId(),
                item.getVehicleId(),
                item.getVehicleSummary(),
                item.getRegistrationNumber(),
                item.getPreviousOdometerKm(),
                item.getCurrentOdometerKm(),
                item.getDistanceTravelledKm(),
                item.getFuelQuantityLitres(),
                item.getFuelPricePerLitre(),
                item.getTotalFuelExpense(),
                item.getMileageKmPerLitre(),
                item.getExpensePerKm(),
                item.getFuelDate(),
                item.getNotes(),
                item.getCreatedAt()
        );
    }

    public record FuelHistorySummaryResponse(
            long totalDistanceKm,
            BigDecimal totalFuelLitres,
            BigDecimal totalFuelExpense,
            BigDecimal averageMileageKmPerLitre,
            BigDecimal averageExpensePerKm,
            List<FuelLogResponse> logs
    ) {
    }
}
