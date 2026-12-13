package com.autocare.order.dto;

public record RazorpayOrderInit(
        String razorpayOrderId,
        String keyId,
        long amountMinorUnits,
        String currency,
        String mode
) {
}
