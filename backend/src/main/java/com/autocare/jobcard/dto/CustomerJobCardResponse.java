package com.autocare.jobcard.dto;

import com.autocare.booking.model.BookedServiceItem;
import com.autocare.booking.model.BookingStatus;
import com.autocare.jobcard.model.AdditionalRecommendation;
import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record CustomerJobCardResponse(
        String id,
        String jobCardNumber,
        String bookingId,
        BookingStatus bookingStatus,
        Instant vehicleReceivedAt,
        String vehicleBrand,
        String vehicleModel,
        int vehicleYear,
        String registrationNumber,
        String customerComplaints,
        String initialInspectionNotes,
        List<BookedServiceItem> selectedServices,
        List<AdditionalRecommendation> additionalRecommendations,
        BigDecimal estimatedServiceCost,
        BigDecimal additionalPartsCost,
        BigDecimal totalEstimatedCost,
        JobCardStatus status,
        LocalDate estimatedCompletionDate,
        Instant deliveredAt,
        int totalTasks,
        int completedTasksCount,
        int pendingTasksCount,
        List<CustomerTaskProgressResponse> tasks,
        String invoiceId,
        Instant createdAt
) {
}
