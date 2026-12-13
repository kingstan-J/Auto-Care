package com.autocare.order.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.config.AppProperties;
import com.autocare.loyalty.service.LoyaltyService;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.order.dto.CheckoutResponse;
import com.autocare.order.dto.CreateOrderRequest;
import com.autocare.order.dto.OrderItemRequest;
import com.autocare.order.dto.OrderResponse;
import com.autocare.order.dto.OrderStatusUpdateRequest;
import com.autocare.order.dto.RazorpayOrderInit;
import com.autocare.order.dto.RefundOrderRequest;
import com.autocare.order.dto.VerifyRazorpayPaymentRequest;
import com.autocare.order.model.FulfillmentType;
import com.autocare.order.model.Order;
import com.autocare.order.model.OrderItemSnapshot;
import com.autocare.order.model.OrderStatus;
import com.autocare.order.repository.OrderRepository;
import com.autocare.payment.model.Payment;
import com.autocare.payment.model.PaymentMethod;
import com.autocare.payment.model.PaymentStatus;
import com.autocare.payment.repository.PaymentRepository;
import com.autocare.payment.service.RazorpayGatewayService;
import com.autocare.product.model.Product;
import com.autocare.product.model.StockMovementReason;
import com.autocare.product.service.ProductService;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final RazorpayGatewayService razorpayGatewayService;
    private final NotificationService notificationService;
    private final LoyaltyService loyaltyService;
    private final AppProperties appProperties;

    public OrderService(
            OrderRepository orderRepository,
            ProductService productService,
            UserRepository userRepository,
            PaymentRepository paymentRepository,
            RazorpayGatewayService razorpayGatewayService,
            NotificationService notificationService,
            LoyaltyService loyaltyService,
            AppProperties appProperties
    ) {
        this.orderRepository = orderRepository;
        this.productService = productService;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.razorpayGatewayService = razorpayGatewayService;
        this.notificationService = notificationService;
        this.loyaltyService = loyaltyService;
        this.appProperties = appProperties;
    }

    public CheckoutResponse placeOrder(CreateOrderRequest request, String customerId) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));

        if (request.fulfillmentType() == FulfillmentType.DELIVERY) {
            if (isBlank(request.shippingAddress()) || isBlank(request.shippingCity())) {
                throw new BusinessException(
                        "Shipping address and city are required for delivery orders",
                        HttpStatus.BAD_REQUEST
                );
            }
        }

        PaymentMethod method = request.paymentMethod() != null
                ? request.paymentMethod()
                : PaymentMethod.RAZORPAY;
        if (method != PaymentMethod.RAZORPAY && method != PaymentMethod.CASH_ON_WORKSHOP) {
            throw new BusinessException(
                    "Supported order payment methods are RAZORPAY or CASH_ON_WORKSHOP",
                    HttpStatus.BAD_REQUEST
            );
        }

        // Consolidate duplicate product IDs in the request before atomic stock reservation
        Map<String, Integer> consolidated = new LinkedHashMap<>();
        for (OrderItemRequest item : request.items()) {
            consolidated.merge(item.productId(), item.quantity(), Integer::sum);
        }

        String orderNumber = generateOrderNumber();
        List<OrderItemSnapshot> snapshots = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        try {
            for (Map.Entry<String, Integer> entry : consolidated.entrySet()) {
                Product product = productService.atomicReserveStock(
                        entry.getKey(),
                        entry.getValue(),
                        orderNumber,
                        customerId
                );

                OrderItemSnapshot snap = new OrderItemSnapshot();
                snap.setProductId(product.getId());
                snap.setSku(product.getSku());
                snap.setProductName(product.getName());
                snap.setCategory(product.getCategory() != null ? product.getCategory().getDisplayName() : null);
                snap.setImageUrl(product.getImageUrl());
                snap.setUnitPrice(product.getPrice().setScale(2, RoundingMode.HALF_UP));
                snap.setQuantity(entry.getValue());
                BigDecimal lineTotal = snap.getUnitPrice()
                        .multiply(BigDecimal.valueOf(entry.getValue()))
                        .setScale(2, RoundingMode.HALF_UP);
                snap.setLineTotal(lineTotal);
                snapshots.add(snap);
                subtotal = subtotal.add(lineTotal);
            }
        } catch (RuntimeException ex) {
            restoreReservedSnapshots(snapshots, orderNumber, customerId, "Compensating stock rollback after failed checkout");
            throw ex;
        }

        BigDecimal taxRate = BigDecimal.valueOf(appProperties.getWorkshop().getDefaultTaxPercent());
        BigDecimal taxAmount = subtotal
                .multiply(taxRate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setCustomerId(customer.getId());
        order.setCustomerName(request.customerName().trim());
        order.setCustomerEmail(customer.getEmail());
        order.setCustomerPhone(request.phone().trim());
        order.setFulfillmentType(request.fulfillmentType());
        order.setShippingAddress(trimToNull(request.shippingAddress()));
        order.setShippingCity(trimToNull(request.shippingCity()));
        order.setPostalCode(trimToNull(request.postalCode()));
        order.setNotes(trimToNull(request.notes()));
        order.setItems(snapshots);
        order.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        order.setTaxRatePercent(taxRate);
        order.setTaxAmount(taxAmount);
        order.setTotalAmount(totalAmount);
        order.setPaymentMethod(method);
        order.setPaymentStatus("PENDING");

        if (method == PaymentMethod.CASH_ON_WORKSHOP) {
            order.setStatus(OrderStatus.CONFIRMED);
            Order saved = orderRepository.save(order);
            notificationService.notify(
                    customer.getId(),
                    NotificationType.ORDER_CONFIRMED,
                    "Spare Parts Order Confirmed",
                    "Order " + saved.getOrderNumber() + " (₹" + saved.getTotalAmount()
                            + ") confirmed for Pay at Workshop.",
                    saved.getId()
            );
            return new CheckoutResponse(OrderResponse.from(saved), null);
        }

        // RAZORPAY flow: create backend gateway order before sending client init params
        RazorpayOrderInit rzpInit;
        try {
            rzpInit = razorpayGatewayService.createGatewayOrder(orderNumber, totalAmount);
        } catch (RuntimeException ex) {
            restoreReservedSnapshots(snapshots, orderNumber, customerId, "Rollback stock after Razorpay init failure");
            throw ex;
        }

        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setRazorpayOrderId(rzpInit.razorpayOrderId());
        Order saved = orderRepository.save(order);
        return new CheckoutResponse(OrderResponse.from(saved), rzpInit);
    }

    public OrderResponse verifyRazorpayPayment(VerifyRazorpayPaymentRequest request, String customerId) {
        Order order = getOwnedOrder(request.orderId(), customerId);
        if (order.getPaymentMethod() != PaymentMethod.RAZORPAY) {
            throw new BusinessException("This order does not use Razorpay checkout", HttpStatus.BAD_REQUEST);
        }
        if ("PAID".equals(order.getPaymentStatus())) {
            throw new BusinessException("Order payment has already been verified", HttpStatus.BAD_REQUEST);
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.REFUNDED) {
            throw new BusinessException("Cannot complete payment for a cancelled or refunded order", HttpStatus.BAD_REQUEST);
        }
        if (order.getRazorpayOrderId() == null || !order.getRazorpayOrderId().equals(request.razorpayOrderId().trim())) {
            throw new BusinessException("Mismatched Razorpay order reference", HttpStatus.BAD_REQUEST);
        }

        boolean valid = razorpayGatewayService.verifySignature(
                request.razorpayOrderId().trim(),
                request.razorpayPaymentId().trim(),
                request.razorpaySignature().trim()
        );
        if (!valid) {
            throw new BusinessException("Invalid Razorpay payment signature verification", HttpStatus.BAD_REQUEST);
        }

        Instant now = Instant.now();
        Payment payment = new Payment();
        payment.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setOrderId(order.getId());
        payment.setCustomerId(order.getCustomerId());
        payment.setPaymentFor("ORDER");
        payment.setRazorpayOrderId(request.razorpayOrderId().trim());
        payment.setRazorpayPaymentId(request.razorpayPaymentId().trim());
        payment.setRazorpaySignature(request.razorpaySignature().trim());
        payment.setAmount(order.getTotalAmount());
        payment.setMethod(PaymentMethod.RAZORPAY);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(now);
        Payment savedPayment = paymentRepository.save(payment);

        order.setPaymentStatus("PAID");
        order.setPaymentId(savedPayment.getId());
        order.setRazorpayPaymentId(request.razorpayPaymentId().trim());
        order.setStatus(OrderStatus.CONFIRMED);
        Order savedOrder = orderRepository.save(order);
        loyaltyService.awardForPaidPartsOrder(
                savedOrder.getCustomerId(),
                savedOrder.getId(),
                savedOrder.getOrderNumber(),
                savedOrder.getTotalAmount()
        );

        notificationService.notify(
                order.getCustomerId(),
                NotificationType.ORDER_CONFIRMED,
                "Spare Parts Payment Verified",
                "Payment verified for order " + savedOrder.getOrderNumber() + " (₹" + savedOrder.getTotalAmount() + ").",
                savedOrder.getId()
        );
        return OrderResponse.from(savedOrder);
    }

    public String createLocalTestCheckoutSignature(String orderId, String razorpayPaymentId, String customerId) {
        Order order = getOwnedOrder(orderId, customerId);
        if (order.getRazorpayOrderId() == null) {
            throw new BusinessException("Order does not have a Razorpay order reference", HttpStatus.BAD_REQUEST);
        }
        return razorpayGatewayService.generateTestSignatureForNonProd(order.getRazorpayOrderId(), razorpayPaymentId);
    }

    public List<OrderResponse> listCustomerOrders(String customerId) {
        return orderRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(OrderResponse::from)
                .toList();
    }

    public OrderResponse getCustomerOrder(String orderId, String customerId) {
        return OrderResponse.from(getOwnedOrder(orderId, customerId));
    }

    public OrderResponse cancelCustomerOrder(String orderId, String customerId) {
        Order order = getOwnedOrder(orderId, customerId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT
                && order.getStatus() != OrderStatus.CONFIRMED
                && order.getStatus() != OrderStatus.PROCESSING) {
            throw new BusinessException(
                    "Order in status " + order.getStatus() + " can no longer be cancelled directly",
                    HttpStatus.BAD_REQUEST
            );
        }

        restoreReservedSnapshots(
                order.getItems(),
                order.getOrderNumber(),
                customerId,
                "Stock restored on customer order cancellation " + order.getOrderNumber()
        );

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());

        if ("PAID".equals(order.getPaymentStatus())) {
            paymentRepository.findByOrderId(order.getId()).ifPresent(p -> {
                p.setStatus(PaymentStatus.REFUNDED);
                paymentRepository.save(p);
            });
            order.setPaymentStatus("REFUNDED");
            order.setRefundNotes("Auto-refunded upon pre-shipment customer cancellation");
        }

        Order saved = orderRepository.save(order);
        notificationService.notify(
                customerId,
                NotificationType.ORDER_STATUS_UPDATED,
                "Order Cancelled",
                "Order " + saved.getOrderNumber() + " has been cancelled and reserved stock released.",
                saved.getId()
        );
        return OrderResponse.from(saved);
    }

    public OrderResponse requestCustomerReturn(String orderId, String customerId, String reason) {
        Order order = getOwnedOrder(orderId, customerId);
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new BusinessException("Returns can only be requested after delivery", HttpStatus.BAD_REQUEST);
        }
        order.setStatus(OrderStatus.RETURN_REQUESTED);
        order.setReturnReason(reason.trim());
        Order saved = orderRepository.save(order);
        return OrderResponse.from(saved);
    }

    public List<OrderResponse> listAllAdminOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(OrderResponse::from)
                .toList();
    }

    public OrderResponse updateAdminOrderStatus(String orderId, OrderStatusUpdateRequest request, String adminUserId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.REFUNDED) {
            throw new BusinessException("Cancelled or refunded orders cannot change status", HttpStatus.BAD_REQUEST);
        }

        OrderStatus target = request.status();
        if (target == OrderStatus.CANCELLED) {
            restoreReservedSnapshots(
                    order.getItems(),
                    order.getOrderNumber(),
                    adminUserId,
                    "Stock restored by workshop administrator cancellation"
            );
            order.setCancelledAt(Instant.now());
        } else if (target == OrderStatus.DELIVERED) {
            order.setDeliveredAt(Instant.now());
        }

        if (request.markCashPaid()
                && order.getPaymentMethod() == PaymentMethod.CASH_ON_WORKSHOP
                && !"PAID".equals(order.getPaymentStatus())) {
            Instant now = Instant.now();
            Payment payment = new Payment();
            payment.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            payment.setOrderId(order.getId());
            payment.setCustomerId(order.getCustomerId());
            payment.setPaymentFor("ORDER");
            payment.setAmount(order.getTotalAmount());
            payment.setMethod(PaymentMethod.CASH_ON_WORKSHOP);
            payment.setStatus(PaymentStatus.PAID);
            payment.setPaidAt(now);
            Payment savedPay = paymentRepository.save(payment);
            order.setPaymentId(savedPay.getId());
            order.setPaymentStatus("PAID");
        }

        order.setStatus(target);
        Order saved = orderRepository.save(order);
        if ("PAID".equals(saved.getPaymentStatus())) {
            loyaltyService.awardForPaidPartsOrder(
                    saved.getCustomerId(),
                    saved.getId(),
                    saved.getOrderNumber(),
                    saved.getTotalAmount()
            );
        }
        notificationService.notify(
                order.getCustomerId(),
                NotificationType.ORDER_STATUS_UPDATED,
                "Order Status: " + saved.getStatus(),
                "Your spare parts order " + saved.getOrderNumber() + " is now " + saved.getStatus() + ".",
                saved.getId()
        );
        return OrderResponse.from(saved);
    }

    public OrderResponse processAdminRefund(String orderId, RefundOrderRequest request, String adminUserId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (order.getStatus() == OrderStatus.REFUNDED) {
            throw new BusinessException("Order has already been refunded", HttpStatus.BAD_REQUEST);
        }

        if (request != null && request.restockItems() && order.getStatus() != OrderStatus.CANCELLED) {
            for (OrderItemSnapshot item : order.getItems()) {
                productService.atomicRestoreStock(
                        item.getProductId(),
                        item.getQuantity(),
                        StockMovementReason.ORDER_RETURN_RESTORE,
                        order.getOrderNumber(),
                        adminUserId,
                        "Restocked upon return/refund for order " + order.getOrderNumber()
                );
            }
        }

        String gatewayRefundRef = null;
        if (order.getPaymentMethod() == PaymentMethod.RAZORPAY
                && "PAID".equals(order.getPaymentStatus())
                && order.getRazorpayPaymentId() != null) {
            gatewayRefundRef = razorpayGatewayService.initiateGatewayRefund(
                    order.getRazorpayPaymentId(),
                    order.getTotalAmount(),
                    request != null ? request.refundNotes() : "Customer return refund"
            );
        }

        paymentRepository.findByOrderId(order.getId()).ifPresent(p -> {
            p.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(p);
        });

        order.setStatus(OrderStatus.REFUNDED);
        order.setPaymentStatus("REFUNDED");
        String baseNote = request != null && !isBlank(request.refundNotes())
                ? request.refundNotes().trim()
                : "Refund processed by workshop administrator";
        order.setRefundNotes(gatewayRefundRef != null ? baseNote + " (Gateway Ref: " + gatewayRefundRef + ")" : baseNote);
        Order saved = orderRepository.save(order);

        notificationService.notify(
                order.getCustomerId(),
                NotificationType.ORDER_REFUNDED,
                "Order Refund Processed",
                "Refund for order " + saved.getOrderNumber() + " has been recorded.",
                saved.getId()
        );
        return OrderResponse.from(saved);
    }

    private void restoreReservedSnapshots(
            List<OrderItemSnapshot> items,
            String orderNumber,
            String actorUserId,
            String notes
    ) {
        for (OrderItemSnapshot snap : items) {
            productService.atomicRestoreStock(
                    snap.getProductId(),
                    snap.getQuantity(),
                    StockMovementReason.ORDER_CANCELLED_RESTORE,
                    orderNumber,
                    actorUserId,
                    notes
            );
        }
    }

    private Order getOwnedOrder(String orderId, String customerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getCustomerId().equals(customerId)) {
            throw new BusinessException("You do not have permission to access this order", HttpStatus.FORBIDDEN);
        }
        return order;
    }

    private String generateOrderNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String rand = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "ORD-" + datePart + "-" + rand;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
