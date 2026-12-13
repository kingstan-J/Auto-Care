package com.autocare.order.dto;

import com.autocare.order.model.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusUpdateRequest(
        @NotNull(message = "Target order status is required")
        OrderStatus status,

        boolean markCashPaid
) {
}
