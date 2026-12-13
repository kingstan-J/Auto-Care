package com.autocare.invoice.dto;

import com.autocare.payment.model.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record PayInvoiceRequest(
        @NotNull(message = "Payment method is required")
        PaymentMethod method
) {
}
