package com.autocare.location.dto;

import com.autocare.location.model.RoadsideAssistanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateRoadsideStatusRequest(
        @NotNull(message = "Status is required")
        RoadsideAssistanceStatus status,

        @Size(max = 400, message = "Dispatch note cannot exceed 400 characters")
        String assignedNote
) {
}
