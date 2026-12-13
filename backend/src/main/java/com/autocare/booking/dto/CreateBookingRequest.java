package com.autocare.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateBookingRequest(
        @NotBlank(message = "Vehicle selection is required")
        String vehicleId,

        @NotEmpty(message = "Select at least one service")
        List<@NotBlank(message = "Service ID cannot be blank") String> serviceIds,

        @NotNull(message = "Preferred appointment date is required")
        LocalDate scheduledDate,

        @NotBlank(message = "Time slot is required")
        @Size(max = 30, message = "Time slot cannot exceed 30 characters")
        String timeSlot,

        @Size(max = 1000, message = "Customer complaints cannot exceed 1000 characters")
        String customerComplaints,

        boolean inspectionRequested,

        @Size(max = 300, message = "Pickup address cannot exceed 300 characters")
        String pickupAddress,

        Double pickupLatitude,

        Double pickupLongitude
) {
    public CreateBookingRequest(
            String vehicleId,
            List<String> serviceIds,
            LocalDate scheduledDate,
            String timeSlot,
            String customerComplaints,
            boolean inspectionRequested
    ) {
        this(vehicleId, serviceIds, scheduledDate, timeSlot, customerComplaints, inspectionRequested, null, null, null);
    }
}
