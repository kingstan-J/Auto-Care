package com.autocare.vehicle.dto;

import com.autocare.vehicle.model.Vehicle;

import java.time.Instant;

public record VehicleResponse(
        String id,
        String customerId,
        String brand,
        String model,
        int manufacturingYear,
        String registrationNumber,
        String fuelType,
        String transmissionType,
        long kilometresDriven,
        String color,
        String notes,
        Instant createdAt
) {
    public static VehicleResponse from(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getCustomerId(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getManufacturingYear(),
                vehicle.getRegistrationNumber(),
                vehicle.getFuelType(),
                vehicle.getTransmissionType(),
                vehicle.getKilometresDriven(),
                vehicle.getColor(),
                vehicle.getNotes(),
                vehicle.getCreatedAt()
        );
    }
}
