package com.autocare.inspection.dto;

import jakarta.validation.constraints.Size;

public record PublishInspectionRequest(
        @Size(max = 500, message = "Review notes cannot exceed 500 characters")
        String adminReviewNotes
) {
}
