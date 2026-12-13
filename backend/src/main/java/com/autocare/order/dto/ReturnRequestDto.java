package com.autocare.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReturnRequestDto(
        @NotBlank(message = "Reason for return is required")
        @Size(max = 400, message = "Return reason cannot exceed 400 characters")
        String reason
) {
}
