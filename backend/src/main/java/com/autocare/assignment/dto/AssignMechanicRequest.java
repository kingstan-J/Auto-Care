package com.autocare.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssignMechanicRequest(
        @NotBlank(message = "Mechanic user ID is required")
        String mechanicId,

        @Size(max = 400, message = "Reason cannot exceed 400 characters")
        String reason
) {
}
