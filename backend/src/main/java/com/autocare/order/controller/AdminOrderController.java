package com.autocare.order.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.order.dto.OrderResponse;
import com.autocare.order.dto.OrderStatusUpdateRequest;
import com.autocare.order.dto.RefundOrderRequest;
import com.autocare.order.service.OrderService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ApiResponse<List<OrderResponse>> listAllOrders() {
        return ApiResponse.ok(orderService.listAllAdminOrders());
    }

    @PatchMapping("/{orderId}/status")
    public ApiResponse<OrderResponse> updateStatus(
            @PathVariable String orderId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody OrderStatusUpdateRequest request
    ) {
        return ApiResponse.ok(
                "Order status updated",
                orderService.updateAdminOrderStatus(orderId, request, currentUser.getUserId())
        );
    }

    @PostMapping("/{orderId}/refund")
    public ApiResponse<OrderResponse> processRefund(
            @PathVariable String orderId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody(required = false) RefundOrderRequest request
    ) {
        return ApiResponse.ok(
                "Order refund processed",
                orderService.processAdminRefund(orderId, request, currentUser.getUserId())
        );
    }
}
