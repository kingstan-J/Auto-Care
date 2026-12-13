package com.autocare.inspection.dto;

import jakarta.validation.constraints.NotBlank;

public record AssignInspectionMechanicRequest(
        @NotBlank(message = "Mechanic ID is required")
        String mechanicId
) {
}
