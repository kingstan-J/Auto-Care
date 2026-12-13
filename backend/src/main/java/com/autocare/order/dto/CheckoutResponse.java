package com.autocare.order.dto;

public record CheckoutResponse(
        OrderResponse order,
        RazorpayOrderInit razorpayOrder
) {
}
