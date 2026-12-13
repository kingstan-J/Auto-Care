package com.autocare.order.dto;

import com.autocare.order.model.FulfillmentType;
import com.autocare.order.model.Order;
import com.autocare.order.model.OrderItemSnapshot;
import com.autocare.order.model.OrderStatus;
import com.autocare.payment.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        String id,
        String orderNumber,
        String customerId,
        String customerName,
        String customerEmail,
        String customerPhone,
        FulfillmentType fulfillmentType,
        String shippingAddress,
        String shippingCity,
        String postalCode,
        String notes,
        List<OrderItemSnapshot> items,
        BigDecimal subtotal,
        BigDecimal taxRatePercent,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        OrderStatus status,
        PaymentMethod paymentMethod,
        String paymentStatus,
        String paymentId,
        String razorpayOrderId,
        String razorpayPaymentId,
        String returnReason,
        String refundNotes,
        Instant cancelledAt,
        Instant deliveredAt,
        Instant createdAt
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomerId(),
                order.getCustomerName(),
                order.getCustomerEmail(),
                order.getCustomerPhone(),
                order.getFulfillmentType(),
                order.getShippingAddress(),
                order.getShippingCity(),
                order.getPostalCode(),
                order.getNotes(),
                order.getItems(),
                order.getSubtotal(),
                order.getTaxRatePercent(),
                order.getTaxAmount(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getPaymentId(),
                order.getRazorpayOrderId(),
                order.getRazorpayPaymentId(),
                order.getReturnReason(),
                order.getRefundNotes(),
                order.getCancelledAt(),
                order.getDeliveredAt(),
                order.getCreatedAt()
        );
    }
}
