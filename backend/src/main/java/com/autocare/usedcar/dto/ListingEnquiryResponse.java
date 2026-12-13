package com.autocare.usedcar.dto;

import com.autocare.usedcar.model.EnquiryStatus;
import com.autocare.usedcar.model.EnquiryType;
import com.autocare.usedcar.model.ListingEnquiry;

import java.time.Instant;
import java.time.LocalDate;

public record ListingEnquiryResponse(
        String id,
        String listingId,
        String listingCode,
        String listingTitle,
        String buyerFirstName,
        EnquiryType type,
        String message,
        LocalDate preferredTestDriveDate,
        String preferredContactNote,
        String sellerReply,
        Instant repliedAt,
        EnquiryStatus status,
        Instant createdAt
) {
    public static ListingEnquiryResponse from(ListingEnquiry eq) {
        String buyerFirst = "Buyer";
        if (eq.getBuyerName() != null && !eq.getBuyerName().isBlank()) {
            buyerFirst = eq.getBuyerName().trim().split("\\s+")[0];
        }
        return new ListingEnquiryResponse(
                eq.getId(),
                eq.getListingId(),
                eq.getListingCode(),
                eq.getListingTitle(),
                buyerFirst,
                eq.getType(),
                eq.getMessage(),
                eq.getPreferredTestDriveDate(),
                eq.getPreferredContactNote(),
                eq.getSellerReply(),
                eq.getRepliedAt(),
                eq.getStatus(),
                eq.getCreatedAt()
        );
    }
}
