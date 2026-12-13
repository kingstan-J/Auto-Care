package com.autocare.product.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateStockRequest(
        @Min(value = 0, message = "New stock quantity cannot be negative")
        Integer newStock,

        Integer adjustment,

        @Size(max = 250, message = "Reason cannot exceed 250 characters")
        String notes
) {
}
