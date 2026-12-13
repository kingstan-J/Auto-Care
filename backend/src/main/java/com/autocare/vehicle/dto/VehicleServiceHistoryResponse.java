package com.autocare.vehicle.dto;

import com.autocare.invoice.model.InvoicePaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record VehicleServiceHistoryResponse(
        String jobCardId,
        String jobCardNumber,
        Instant serviceDate,
        List<String> servicesPerformed,
        List<String> partsReplaced,
        BigDecimal amountPaid,
        BigDecimal totalEstimatedCost,
        String invoiceId,
        String invoiceNumber,
        InvoicePaymentStatus paymentStatus,
        List<String> mechanicNotes
) {
}
