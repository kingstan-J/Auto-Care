package com.autocare.usedcar.dto;

import com.autocare.usedcar.model.EnquiryType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateListingEnquiryRequest(
        @NotNull(message = "Enquiry type is required")
        EnquiryType type,

        @NotBlank(message = "Message is required")
        @Size(min = 5, max = 1000, message = "Message must be between 5 and 1000 characters")
        String message,

        @FutureOrPresent(message = "Preferred test drive date cannot be in the past")
        LocalDate preferredTestDriveDate,

        @Size(max = 150, message = "Preferred contact note cannot exceed 150 characters")
        String preferredContactNote
) {
}
