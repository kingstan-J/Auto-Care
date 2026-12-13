package com.autocare.jobcard.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateJobCardRequest(
        @Size(max = 1000, message = "Initial inspection notes cannot exceed 1000 characters")
        String initialInspectionNotes,

        @Size(max = 1000, message = "Customer complaints cannot exceed 1000 characters")
        String customerComplaints,

        @DecimalMin(value = "0.0", message = "Estimated service cost cannot be negative")
        BigDecimal estimatedServiceCost
) {
}
