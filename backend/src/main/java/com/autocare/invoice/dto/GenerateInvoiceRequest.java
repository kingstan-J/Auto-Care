package com.autocare.invoice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record GenerateInvoiceRequest(
        @DecimalMin(value = "0.0", message = "Discount cannot be negative")
        BigDecimal discountAmount,

        @DecimalMin(value = "0.0", message = "Tax rate cannot be negative")
        @DecimalMax(value = "50.0", message = "Tax rate cannot exceed 50%")
        BigDecimal taxRatePercent
) {
}
