package com.autocare.usedcar.dto;

import com.autocare.inspection.dto.VehicleInspectionResponse;
import com.autocare.usedcar.model.UsedCarListing;
import com.autocare.usedcar.model.UsedCarListingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record UsedCarListingResponse(
        String id,
        String listingCode,
        String sellerFirstName,
        String sellerCity,
        boolean workshopOwned,
        String title,
        String brand,
        String model,
        String variant,
        int manufacturingYear,
        long kilometresDriven,
        String fuelType,
        String transmission,
        int ownershipCount,
        BigDecimal expectedPrice,
        String location,
        String insuranceDetails,
        String maskedRegistration,
        String fullRegistrationDetails,
        String color,
        String description,
        List<String> images,
        UsedCarListingStatus status,
        String publishedInspectionId,
        VehicleInspectionResponse publishedInspection,
        Instant createdAt,
        Instant updatedAt
) {
    public static UsedCarListingResponse from(
            UsedCarListing car,
            boolean includeOwnerPrivateFields,
            VehicleInspectionResponse publishedInspection
    ) {
        String firstName = "Customer";
        if (car.getSellerName() != null && !car.getSellerName().isBlank()) {
            firstName = car.getSellerName().trim().split("\\s+")[0];
        }
        return new UsedCarListingResponse(
                car.getId(),
                car.getListingCode(),
                firstName,
                car.getSellerCity(),
                false,
                car.getTitle(),
                car.getBrand(),
                car.getModel(),
                car.getVariant(),
                car.getManufacturingYear(),
                car.getKilometresDriven(),
                car.getFuelType(),
                car.getTransmission(),
                car.getOwnershipCount(),
                car.getExpectedPrice(),
                car.getLocation(),
                car.getInsuranceDetails(),
                maskRegistration(car.getRegistrationDetails()),
                includeOwnerPrivateFields ? car.getRegistrationDetails() : null,
                car.getColor(),
                car.getDescription(),
                car.getImages(),
                car.getStatus(),
                car.getPublishedInspectionId(),
                publishedInspection,
                car.getCreatedAt(),
                car.getUpdatedAt()
        );
    }

    public static String maskRegistration(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Verified on Inspection";
        }
        String clean = raw.trim();
        if (clean.length() <= 4) {
            return "****";
        }
        int visiblePrefix = Math.min(4, clean.length() - 2);
        return clean.substring(0, visiblePrefix) + "****" + clean.substring(clean.length() - 2);
    }
}
