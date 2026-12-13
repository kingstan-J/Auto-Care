package com.autocare.order.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.order.dto.CheckoutResponse;
import com.autocare.order.dto.CreateOrderRequest;
import com.autocare.order.dto.OrderResponse;
import com.autocare.order.dto.ReturnRequestDto;
import com.autocare.order.service.OrderService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/v1/orders")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerOrderController {

    private final OrderService orderService;

    public CustomerOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CheckoutResponse>> placeOrder(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        CheckoutResponse checkout = orderService.placeOrder(request, currentUser.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Spare parts order created", checkout));
    }

    @GetMapping("/me")
    public ApiResponse<List<OrderResponse>> listMyOrders(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResponse.ok(orderService.listCustomerOrders(currentUser.getUserId()));
    }

    @GetMapping("/me/{orderId}")
    public ApiResponse<OrderResponse> getMyOrder(
            @PathVariable String orderId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(orderService.getCustomerOrder(orderId, currentUser.getUserId()));
    }

    @PatchMapping("/me/{orderId}/cancel")
    public ApiResponse<OrderResponse> cancelMyOrder(
            @PathVariable String orderId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(
                "Order cancelled and inventory restored",
                orderService.cancelCustomerOrder(orderId, currentUser.getUserId())
        );
    }

    @PostMapping("/me/{orderId}/return")
    public ApiResponse<OrderResponse> requestReturn(
            @PathVariable String orderId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody ReturnRequestDto request
    ) {
        return ApiResponse.ok(
                "Return request submitted to workshop administrator",
                orderService.requestCustomerReturn(orderId, currentUser.getUserId(), request.reason())
        );
    }
}
