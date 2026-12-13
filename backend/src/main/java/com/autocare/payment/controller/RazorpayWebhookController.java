package com.autocare.payment.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.common.exception.BusinessException;
import com.autocare.invoice.model.Invoice;
import com.autocare.invoice.repository.InvoiceRepository;
import com.autocare.invoice.service.InvoiceService;
import com.autocare.order.model.Order;
import com.autocare.order.model.OrderStatus;
import com.autocare.order.repository.OrderRepository;
import com.autocare.payment.model.Payment;
import com.autocare.payment.model.PaymentMethod;
import com.autocare.payment.model.PaymentStatus;
import com.autocare.payment.model.ProcessedWebhookEvent;
import com.autocare.payment.repository.PaymentRepository;
import com.autocare.payment.repository.ProcessedWebhookEventRepository;
import com.autocare.payment.service.RazorpayGatewayService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/webhooks/razorpay")
public class RazorpayWebhookController {

    private final RazorpayGatewayService razorpayGatewayService;
    private final ProcessedWebhookEventRepository webhookRepository;
    private final OrderRepository orderRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final InvoiceService invoiceService;
    private final ObjectMapper objectMapper;

    public RazorpayWebhookController(
            RazorpayGatewayService razorpayGatewayService,
            ProcessedWebhookEventRepository webhookRepository,
            OrderRepository orderRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            InvoiceService invoiceService,
            ObjectMapper objectMapper
    ) {
        this.razorpayGatewayService = razorpayGatewayService;
        this.webhookRepository = webhookRepository;
        this.orderRepository = orderRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.invoiceService = invoiceService;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public ApiResponse<Map<String, String>> handleWebhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "x-razorpay-event-id", required = false) String eventIdHeader
    ) {
        if (!razorpayGatewayService.verifyWebhookSignature(rawBody, signature)) {
            throw new BusinessException("Invalid Razorpay webhook signature", HttpStatus.BAD_REQUEST);
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(rawBody);
        } catch (Exception ex) {
            throw new BusinessException("Malformed webhook JSON payload", HttpStatus.BAD_REQUEST);
        }

        String eventType = root.path("event").asText("");
        JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
        JsonNode refundEntity = root.path("payload").path("refund").path("entity");
        String entityId = !paymentEntity.path("id").asText("").isBlank()
                ? paymentEntity.path("id").asText("")
                : refundEntity.path("id").asText("");
        String rzpOrderId = paymentEntity.path("order_id").asText("");

        String eventKey = (eventIdHeader != null && !eventIdHeader.isBlank())
                ? eventIdHeader.trim()
                : eventType + ":" + entityId + ":" + rzpOrderId;

        try {
            webhookRepository.save(new ProcessedWebhookEvent(eventKey, "RAZORPAY", eventType, "PROCESSING"));
        } catch (DuplicateKeyException ex) {
            return ApiResponse.ok(
                    "Duplicate webhook event ignored",
                    Map.of("eventKey", eventKey, "status", "DUPLICATE_IGNORED")
            );
        }

        String outcome = switch (eventType) {
            case "payment.captured" -> reconcileCapturedPayment(rzpOrderId, entityId, signature);
            case "payment.failed" -> reconcileFailedPayment(rzpOrderId);
            case "refund.processed" -> reconcileRefund(refundEntity.path("payment_id").asText(entityId));
            default -> "IGNORED_EVENT";
        };

        return ApiResponse.ok(
                "Razorpay webhook verified and processed",
                Map.of("eventKey", eventKey, "event", eventType, "outcome", outcome)
        );
    }

    private String reconcileCapturedPayment(String rzpOrderId, String rzpPaymentId, String signature) {
        if (rzpOrderId == null || rzpOrderId.isBlank()) {
            return "NO_ORDER_ID";
        }
        Order order = orderRepository.findByRazorpayOrderId(rzpOrderId).orElse(null);
        if (order != null) {
            if (!"PAID".equals(order.getPaymentStatus())) {
                Payment payment = paymentRepository.findByOrderId(order.getId()).orElseGet(Payment::new);
                if (payment.getPaymentReference() == null) {
                    payment.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                }
                payment.setOrderId(order.getId());
                payment.setCustomerId(order.getCustomerId());
                payment.setPaymentFor("ORDER");
                payment.setRazorpayOrderId(rzpOrderId);
                payment.setRazorpayPaymentId(rzpPaymentId);
                payment.setRazorpaySignature(signature);
                payment.setAmount(order.getTotalAmount());
                payment.setMethod(PaymentMethod.RAZORPAY);
                payment.setStatus(PaymentStatus.PAID);
                payment.setPaidAt(Instant.now());
                Payment savedPay = paymentRepository.save(payment);

                order.setPaymentStatus("PAID");
                order.setPaymentId(savedPay.getId());
                order.setRazorpayPaymentId(rzpPaymentId);
                if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
                    order.setStatus(OrderStatus.CONFIRMED);
                }
                orderRepository.save(order);
            }
            return "ORDER_RECONCILED";
        }

        Invoice invoice = invoiceRepository.findByRazorpayOrderId(rzpOrderId).orElse(null);
        if (invoice != null) {
            invoiceService.recordRazorpayInvoicePaid(invoice, rzpOrderId, rzpPaymentId, signature);
            return "INVOICE_RECONCILED";
        }
        return "TARGET_NOT_FOUND";
    }

    private String reconcileFailedPayment(String rzpOrderId) {
        if (rzpOrderId == null || rzpOrderId.isBlank()) {
            return "NO_ORDER_ID";
        }
        Order order = orderRepository.findByRazorpayOrderId(rzpOrderId).orElse(null);
        if (order != null && !"PAID".equals(order.getPaymentStatus())) {
            order.setPaymentStatus("FAILED");
            orderRepository.save(order);
            return "ORDER_MARKED_FAILED";
        }
        return "NO_ACTION";
    }

    private String reconcileRefund(String rzpPaymentId) {
        if (rzpPaymentId == null || rzpPaymentId.isBlank()) {
            return "NO_PAYMENT_ID";
        }
        Payment payment = paymentRepository.findByRazorpayPaymentId(rzpPaymentId).orElse(null);
        if (payment == null) {
            return "PAYMENT_NOT_FOUND";
        }
        payment.setStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);
        if (payment.getOrderId() != null) {
            orderRepository.findById(payment.getOrderId()).ifPresent(o -> {
                o.setPaymentStatus("REFUNDED");
                o.setStatus(OrderStatus.REFUNDED);
                orderRepository.save(o);
            });
        }
        return "REFUND_RECONCILED";
    }
}
