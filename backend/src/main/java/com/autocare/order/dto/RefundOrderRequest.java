package com.autocare.order.dto;

import jakarta.validation.constraints.Size;

public record RefundOrderRequest(
        boolean restockItems,

        @Size(max = 300, message = "Refund notes cannot exceed 300 characters")
        String refundNotes
) {
}
