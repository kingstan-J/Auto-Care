package com.autocare.ai.damage.dto;

import com.autocare.ai.damage.model.DetectedDamageArea;
import com.autocare.ai.damage.model.VehicleDamageAssessment;

import java.time.Instant;
import java.util.List;

public record DamageAssessmentResponse(
        String id,
        String customerId,
        String vehicleId,
        String vehicleSummary,
        String imageUrl,
        String customerNotes,
        String analysisStatus,
        String providerName,
        String summary,
        String disclaimer,
        boolean costQuoteGenerated,
        List<DetectedDamageArea> detectedAreas,
        Instant createdAt
) {
    public static DamageAssessmentResponse from(VehicleDamageAssessment item) {
        return new DamageAssessmentResponse(
                item.getId(),
                item.getCustomerId(),
                item.getVehicleId(),
                item.getVehicleSummary(),
                item.getImageUrl(),
                item.getCustomerNotes(),
                item.getAnalysisStatus(),
                item.getProviderName(),
                item.getSummary(),
                item.getDisclaimer(),
                item.isCostQuoteGenerated(),
                item.getDetectedAreas(),
                item.getCreatedAt()
        );
    }
}
