package com.autocare.jobcard.dto;

import jakarta.validation.constraints.Size;

public record CreateJobCardRequest(
        @Size(max = 1000, message = "Initial inspection notes cannot exceed 1000 characters")
        String initialInspectionNotes,

        @Size(max = 1000, message = "Customer complaints cannot exceed 1000 characters")
        String customerComplaints
) {
}
