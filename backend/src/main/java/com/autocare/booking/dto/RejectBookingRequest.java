package com.autocare.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectBookingRequest(
        @NotBlank(message = "Reason is required when rejecting a booking")
        @Size(max = 400, message = "Reason cannot exceed 400 characters")
        String reason
) {
}
