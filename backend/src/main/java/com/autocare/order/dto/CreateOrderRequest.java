package com.autocare.order.dto;

import com.autocare.order.model.FulfillmentType;
import com.autocare.payment.model.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @NotBlank(message = "Customer contact name is required")
        @Size(max = 100, message = "Customer name cannot exceed 100 characters")
        String customerName,

        @NotBlank(message = "Contact phone number is required")
        @Size(min = 7, max = 25, message = "Enter a valid phone number")
        String phone,

        @NotNull(message = "Fulfillment type is required")
        FulfillmentType fulfillmentType,

        String shippingAddress,
        String shippingCity,
        String postalCode,
        String notes,

        PaymentMethod paymentMethod,

        @NotEmpty(message = "Cart must contain at least one product")
        @Valid
        List<OrderItemRequest> items
) {
}
