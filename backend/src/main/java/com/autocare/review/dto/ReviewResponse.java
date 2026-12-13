package com.autocare.review.dto;

import com.autocare.review.model.Review;

import java.time.Instant;

public record ReviewResponse(
        String id,
        String customerName,
        String jobCardId,
        String vehicleSummary,
        String servicesSummary,
        int rating,
        String title,
        String comment,
        Instant reviewDate
) {
    public static ReviewResponse from(Review r) {
        return new ReviewResponse(
                r.getId(),
                r.getCustomerName(),
                r.getJobCardId(),
                r.getVehicleSummary(),
                r.getServicesSummary(),
                r.getRating(),
                r.getTitle(),
                r.getComment(),
                r.getReviewDate()
        );
    }
}
