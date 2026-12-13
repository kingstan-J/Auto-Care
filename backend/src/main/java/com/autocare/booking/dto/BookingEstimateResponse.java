package com.autocare.booking.dto;

import com.autocare.booking.model.BookedServiceItem;

import java.math.BigDecimal;
import java.util.List;

public record BookingEstimateResponse(
        List<BookedServiceItem> selectedServices,
        BigDecimal estimatedLabourCost,
        BigDecimal estimatedSparePartsCost,
        BigDecimal additionalCharges,
        BigDecimal estimatedTotal,
        int totalEstimatedDurationMinutes,
        String disclaimer
) {
}
