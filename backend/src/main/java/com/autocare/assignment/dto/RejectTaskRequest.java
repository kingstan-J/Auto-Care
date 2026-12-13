package com.autocare.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectTaskRequest(
        @NotBlank(message = "Rejection reason is required")
        @Size(max = 400, message = "Rejection reason cannot exceed 400 characters")
        String reason
) {
}
