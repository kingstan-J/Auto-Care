package com.autocare.booking.dto;

import com.autocare.booking.model.BookedServiceItem;
import com.autocare.booking.model.Booking;
import com.autocare.booking.model.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record BookingResponse(
        String id,
        String bookingNumber,
        String customerId,
        String customerName,
        String customerPhone,
        String vehicleId,
        String vehicleSummary,
        String registrationNumber,
        List<BookedServiceItem> services,
        BigDecimal estimatedTotal,
        LocalDate scheduledDate,
        String timeSlot,
        String customerComplaints,
        boolean inspectionRequested,
        BookingStatus status,
        String rejectionReason,
        Instant receivedAt,
        Instant completedAt,
        String jobCardId,
        String pickupAddress,
        Double pickupLatitude,
        Double pickupLongitude,
        Instant createdAt
) {
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getBookingNumber(),
                booking.getCustomerId(),
                booking.getCustomerName(),
                booking.getCustomerPhone(),
                booking.getVehicleId(),
                booking.getVehicleSummary(),
                booking.getRegistrationNumber(),
                booking.getServices(),
                booking.getEstimatedTotal(),
                booking.getScheduledDate(),
                booking.getTimeSlot(),
                booking.getCustomerComplaints(),
                booking.isInspectionRequested(),
                booking.getStatus(),
                booking.getRejectionReason(),
                booking.getReceivedAt(),
                booking.getCompletedAt(),
                booking.getJobCardId(),
                booking.getPickupAddress(),
                booking.getPickupLatitude(),
                booking.getPickupLongitude(),
                booking.getCreatedAt()
        );
    }
}
