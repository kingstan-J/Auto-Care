package com.autocare.location.dto;

import com.autocare.location.model.BreakdownCategory;
import com.autocare.location.model.RoadsideAssistanceRequest;
import com.autocare.location.model.RoadsideAssistanceStatus;

import java.time.Instant;

public record RoadsideAssistanceResponse(
        String id,
        String requestNumber,
        String customerId,
        String customerName,
        String customerPhone,
        String contactNumber,
        String vehicleId,
        String vehicleSummary,
        String registrationNumber,
        BreakdownCategory breakdownCategory,
        String issueDescription,
        String locationLabel,
        double latitude,
        double longitude,
        String googleMapsUrl,
        RoadsideAssistanceStatus status,
        String assignedNote,
        Instant dispatchedAt,
        Instant resolvedAt,
        Instant createdAt
) {
    public static RoadsideAssistanceResponse from(RoadsideAssistanceRequest item) {
        return new RoadsideAssistanceResponse(
                item.getId(),
                item.getRequestNumber(),
                item.getCustomerId(),
                item.getCustomerName(),
                item.getCustomerPhone(),
                item.getContactNumber() != null ? item.getContactNumber() : item.getCustomerPhone(),
                item.getVehicleId(),
                item.getVehicleSummary(),
                item.getRegistrationNumber(),
                item.getBreakdownCategory() != null ? item.getBreakdownCategory() : BreakdownCategory.OTHER,
                item.getIssueDescription(),
                item.getLocationLabel(),
                item.getLatitude(),
                item.getLongitude(),
                item.getGoogleMapsUrl(),
                item.getStatus(),
                item.getAssignedNote(),
                item.getDispatchedAt(),
                item.getResolvedAt(),
                item.getCreatedAt()
        );
    }
}
