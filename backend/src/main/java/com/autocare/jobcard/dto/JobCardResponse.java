package com.autocare.jobcard.dto;

import com.autocare.assignment.dto.WorkAssignmentResponse;
import com.autocare.booking.model.BookedServiceItem;
import com.autocare.jobcard.model.AdditionalRecommendation;
import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record JobCardResponse(
        String id,
        String jobCardNumber,
        String bookingId,
        String customerId,
        String customerName,
        String customerEmail,
        String customerPhone,
        String vehicleId,
        String vehicleBrand,
        String vehicleModel,
        int vehicleYear,
        String registrationNumber,
        long kilometresDriven,
        String customerComplaints,
        String initialInspectionNotes,
        List<BookedServiceItem> selectedServices,
        List<AdditionalRecommendation> additionalRecommendations,
        BigDecimal estimatedServiceCost,
        BigDecimal additionalPartsCost,
        BigDecimal totalEstimatedCost,
        JobCardStatus status,
        Instant deliveredAt,
        String deliveryConfirmedByAdminId,
        List<WorkAssignmentResponse> assignments,
        Instant createdAt
) {
    public static JobCardResponse from(JobCard card, List<WorkAssignmentResponse> assignments) {
        return new JobCardResponse(
                card.getId(),
                card.getJobCardNumber(),
                card.getBookingId(),
                card.getCustomerId(),
                card.getCustomerName(),
                card.getCustomerEmail(),
                card.getCustomerPhone(),
                card.getVehicleId(),
                card.getVehicleBrand(),
                card.getVehicleModel(),
                card.getVehicleYear(),
                card.getRegistrationNumber(),
                card.getKilometresDriven(),
                card.getCustomerComplaints(),
                card.getInitialInspectionNotes(),
                card.getSelectedServices(),
                card.getAdditionalRecommendations(),
                card.getEstimatedServiceCost(),
                card.getAdditionalPartsCost(),
                card.getTotalEstimatedCost(),
                card.getStatus(),
                card.getDeliveredAt(),
                card.getDeliveryConfirmedByAdminId(),
                assignments,
                card.getCreatedAt()
        );
    }
}
