package com.autocare.assignment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateWorkAssignmentRequest(
        String serviceId,

        String departmentId,

        @NotBlank(message = "Task title is required")
        @Size(max = 140, message = "Task title cannot exceed 140 characters")
        String taskTitle,

        @Size(max = 600, message = "Task description cannot exceed 600 characters")
        String taskDescription,

        @DecimalMin(value = "0.0", message = "Estimated cost cannot be negative")
        BigDecimal estimatedCost,

        @Min(value = 15, message = "Estimated duration must be at least 15 minutes")
        int estimatedDurationMinutes,

        String mechanicId
) {
}
