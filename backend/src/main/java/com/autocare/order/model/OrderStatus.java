package com.autocare.order.model;

public enum OrderStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    PROCESSING,
    READY_FOR_PICKUP,
    SHIPPED,
    DELIVERED,
    CANCELLED,
    RETURN_REQUESTED,
    REFUNDED
}
