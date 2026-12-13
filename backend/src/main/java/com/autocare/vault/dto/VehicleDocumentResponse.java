package com.autocare.vault.dto;

import com.autocare.vault.model.DocumentCategory;
import com.autocare.vault.model.VehicleDocument;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record VehicleDocumentResponse(
        String id,
        String vehicleId,
        String vehicleSummary,
        String registrationNumber,
        DocumentCategory category,
        String title,
        String documentNumber,
        String issuerName,
        LocalDate issueDate,
        LocalDate expiryDate,
        Long daysUntilExpiry,
        String expiryStatus,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        String notes,
        Instant createdAt
) {
    public static VehicleDocumentResponse from(VehicleDocument doc) {
        Long days = null;
        String expStatus = "NO_EXPIRY";
        if (doc.getExpiryDate() != null) {
            days = ChronoUnit.DAYS.between(LocalDate.now(), doc.getExpiryDate());
            if (days < 0) {
                expStatus = "EXPIRED";
            } else if (days <= 30) {
                expStatus = "EXPIRING_SOON";
            } else {
                expStatus = "VALID";
            }
        }
        return new VehicleDocumentResponse(
                doc.getId(),
                doc.getVehicleId(),
                doc.getVehicleSummary(),
                doc.getRegistrationNumber(),
                doc.getCategory(),
                doc.getTitle(),
                doc.getDocumentNumber(),
                doc.getIssuerName(),
                doc.getIssueDate(),
                doc.getExpiryDate(),
                days,
                expStatus,
                doc.getOriginalFilename(),
                doc.getContentType(),
                doc.getFileSizeBytes(),
                doc.getNotes(),
                doc.getCreatedAt()
        );
    }
}
