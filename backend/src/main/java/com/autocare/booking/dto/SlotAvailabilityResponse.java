package com.autocare.booking.dto;

public record SlotAvailabilityResponse(
        String timeSlot,
        long bookedCount,
        int capacity,
        boolean available
) {
}
