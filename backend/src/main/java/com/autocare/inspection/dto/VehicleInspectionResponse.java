package com.autocare.inspection.dto;

import com.autocare.inspection.model.ConditionRating;
import com.autocare.inspection.model.InspectionCategory;
import com.autocare.inspection.model.InspectionCategoryObservation;
import com.autocare.inspection.model.InspectionStatus;
import com.autocare.inspection.model.VehicleInspection;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record VehicleInspectionResponse(
        String id,
        String inspectionNumber,
        String listingId,
        String listingCode,
        String requesterId,
        String requesterName,
        String assignedMechanicId,
        String assignedMechanicFirstName,
        String assignedMechanicName,
        String brand,
        String model,
        String variant,
        int manufacturingYear,
        long kilometresDriven,
        String registrationMasked,
        String requestNotes,
        LocalDate preferredDate,
        List<CategoryFindingView> categoryFindings,
        List<String> inspectionPhotos,
        String mechanicRemarks,
        String adminReviewNotes,
        String disclaimer,
        InspectionStatus status,
        Instant completedByMechanicAt,
        Instant publishedAt,
        Instant createdAt
) {
    public record CategoryFindingView(
            InspectionCategory category,
            String categoryLabel,
            ConditionRating conditionRating,
            String observations
    ) {
        public static CategoryFindingView from(InspectionCategoryObservation obs) {
            return new CategoryFindingView(
                    obs.getCategory(),
                    obs.getCategory() != null ? obs.getCategory().getLabel() : null,
                    obs.getConditionRating(),
                    obs.getObservations()
            );
        }
    }

    public static VehicleInspectionResponse from(VehicleInspection insp, boolean includeInternalNames) {
        String mechFirst = null;
        if (insp.getAssignedMechanicName() != null && !insp.getAssignedMechanicName().isBlank()) {
            mechFirst = insp.getAssignedMechanicName().trim().split("\\s+")[0];
        }
        return new VehicleInspectionResponse(
                insp.getId(),
                insp.getInspectionNumber(),
                insp.getListingId(),
                insp.getListingCode(),
                includeInternalNames ? insp.getRequesterId() : null,
                includeInternalNames ? insp.getRequesterName() : null,
                includeInternalNames ? insp.getAssignedMechanicId() : null,
                mechFirst,
                includeInternalNames ? insp.getAssignedMechanicName() : null,
                insp.getBrand(),
                insp.getModel(),
                insp.getVariant(),
                insp.getManufacturingYear(),
                insp.getKilometresDriven(),
                insp.getRegistrationMasked(),
                insp.getRequestNotes(),
                insp.getPreferredDate(),
                insp.getCategoryFindings().stream().map(CategoryFindingView::from).toList(),
                insp.getInspectionPhotos(),
                insp.getMechanicRemarks(),
                insp.getAdminReviewNotes(),
                insp.getDisclaimer(),
                insp.getStatus(),
                insp.getCompletedByMechanicAt(),
                insp.getPublishedAt(),
                insp.getCreatedAt()
        );
    }
}
