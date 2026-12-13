package com.autocare.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RescheduleBookingRequest(
        @NotNull(message = "New appointment date is required")
        LocalDate scheduledDate,

        @NotBlank(message = "Time slot is required")
        @Size(max = 30, message = "Time slot cannot exceed 30 characters")
        String timeSlot
) {
}
