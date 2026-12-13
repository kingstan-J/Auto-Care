package com.autocare.payment.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.invoice.dto.InvoiceResponse;
import com.autocare.invoice.service.InvoiceService;
import com.autocare.order.dto.OrderResponse;
import com.autocare.order.dto.VerifyRazorpayPaymentRequest;
import com.autocare.order.service.OrderService;
import com.autocare.payment.service.RazorpayGatewayService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments/razorpay")
@PreAuthorize("hasRole('CUSTOMER')")
public class RazorpayPaymentController {

    private final OrderService orderService;
    private final InvoiceService invoiceService;
    private final RazorpayGatewayService razorpayGatewayService;

    public RazorpayPaymentController(
            OrderService orderService,
            InvoiceService invoiceService,
            RazorpayGatewayService razorpayGatewayService
    ) {
        this.orderService = orderService;
        this.invoiceService = invoiceService;
        this.razorpayGatewayService = razorpayGatewayService;
    }

    @PostMapping("/verify")
    public ApiResponse<OrderResponse> verifyPayment(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody VerifyRazorpayPaymentRequest request
    ) {
        return ApiResponse.ok(
                "Razorpay payment verified and order confirmed",
                orderService.verifyRazorpayPayment(request, currentUser.getUserId())
        );
    }

    @PostMapping("/verify-invoice")
    public ApiResponse<InvoiceResponse> verifyInvoicePayment(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody VerifyRazorpayPaymentRequest request
    ) {
        return ApiResponse.ok(
                "Razorpay invoice payment verified and paid",
                invoiceService.verifyRazorpayInvoicePayment(
                        request.orderId(),
                        request.razorpayOrderId(),
                        request.razorpayPaymentId(),
                        request.razorpaySignature(),
                        currentUser.getUserId()
                )
        );
    }

    @GetMapping("/status/{razorpayPaymentId}")
    public ApiResponse<Map<String, String>> lookupPaymentStatus(@PathVariable String razorpayPaymentId) {
        String status = razorpayGatewayService.fetchPaymentStatus(razorpayPaymentId);
        return ApiResponse.ok(Map.of(
                "razorpayPaymentId", razorpayPaymentId,
                "gatewayStatus", status
        ));
    }

    @PostMapping("/test-checkout-sign")
    public ApiResponse<Map<String, String>> generateNonProdTestSignature(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody Map<String, String> payload
    ) {
        String orderId = payload.get("orderId");
        String razorpayPaymentId = "pay_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        String signature = orderService.createLocalTestCheckoutSignature(
                orderId,
                razorpayPaymentId,
                currentUser.getUserId()
        );
        return ApiResponse.ok(Map.of(
                "razorpayPaymentId", razorpayPaymentId,
                "razorpaySignature", signature
        ));
    }

    @PostMapping("/test-invoice-sign")
    public ApiResponse<Map<String, String>> generateNonProdTestInvoiceSignature(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody Map<String, String> payload
    ) {
        String invoiceId = payload.get("invoiceId");
        String razorpayPaymentId = "pay_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        String signature = invoiceService.createTestSignatureForInvoice(
                invoiceId,
                razorpayPaymentId,
                currentUser.getUserId()
        );
        return ApiResponse.ok(Map.of(
                "razorpayPaymentId", razorpayPaymentId,
                "razorpaySignature", signature
        ));
    }
}
