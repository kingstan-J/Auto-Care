package com.autocare;

import com.autocare.customer.repository.CustomerRepository;
import com.autocare.customer.service.CustomerService;
import com.autocare.notification.repository.NotificationRepository;
import com.autocare.order.repository.OrderRepository;
import com.autocare.payment.model.Payment;
import com.autocare.payment.model.PaymentStatus;
import com.autocare.payment.repository.PaymentRepository;
import com.autocare.payment.service.RazorpayGatewayService;
import com.autocare.product.repository.ProductRepository;
import com.autocare.product.repository.StockMovementRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.jwt.secret=dGVzdC1zZWNyZXQta2V5LWZvci1hdXRvY2FyZS1qd3QtdGVzdGluZy0yNTYtYml0cw==",
        "app.jwt.expiration-ms=3600000"
})
class SparePartsEcommerceIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private CustomerService customerService;
    @Autowired private ProductRepository productRepository;
    @Autowired private StockMovementRepository stockMovementRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private RazorpayGatewayService razorpayGatewayService;
    @Autowired private PasswordEncoder passwordEncoder;

    private final List<String> createdUserEmails = new ArrayList<>();
    private final List<String> createdProductIds = new ArrayList<>();
    private final List<String> createdOrderIds = new ArrayList<>();
    private String customerUserId;
    private String adminToken;
    private String customerToken;

    @BeforeEach
    void setup() throws Exception {
        cleanup();
        User admin = createTestUser("P6 Admin", "p6-admin@autocare.local", Role.ADMIN);
        User customer = createTestUser("P6 Customer", "p6-cust@autocare.local", Role.CUSTOMER);
        customerUserId = customer.getId();
        customerService.createProfileForUser(customer.getId(), "99 Parts St", "Austin");

        adminToken = login("/api/v1/auth/admin/login", admin.getEmail());
        customerToken = login("/api/v1/auth/login", customer.getEmail());
    }

    @AfterEach
    void cleanup() {
        for (String orderId : createdOrderIds) {
            paymentRepository.findByOrderId(orderId).ifPresent(paymentRepository::delete);
            orderRepository.deleteById(orderId);
        }
        createdOrderIds.clear();

        for (String prodId : createdProductIds) {
            stockMovementRepository.findAllByProductIdOrderByCreatedAtDesc(prodId)
                    .forEach(stockMovementRepository::delete);
            productRepository.deleteById(prodId);
        }
        createdProductIds.clear();

        if (customerUserId != null) {
            notificationRepository.findAllByUserIdOrderByCreatedAtDesc(customerUserId)
                    .forEach(notificationRepository::delete);
            customerUserId = null;
        }
        for (String email : createdUserEmails) {
            userRepository.findByEmailIgnoreCase(email).ifPresent(u -> {
                customerRepository.findByUserId(u.getId()).ifPresent(customerRepository::delete);
                userRepository.delete(u);
            });
        }
        createdUserEmails.clear();
    }

    @Test
    void fullEcommerceLifecycleCompatibilityConcurrencySnapshotAndRazorpayVerification() throws Exception {
        String uniqueSku = "P6-BRK-" + (System.nanoTime() % 100000);
        String createBody = """
                {
                  "sku": "%s",
                  "name": "Brembo Ceramic Pad Kit",
                  "category": "Brake Parts",
                  "brand": "AutoCare Workshop OEM",
                  "summary": "Low dust front pads",
                  "description": "High friction coefficient front brake kit.",
                  "price": 100.00,
                  "stockQuantity": 4,
                  "active": true,
                  "universalFit": false,
                  "compatibleVehicles": [
                    { "brand": "Honda", "model": "Civic", "yearFrom": 2018, "yearTo": 2024, "fuelType": "Petrol" }
                  ]
                }
                """.formatted(uniqueSku);

        // 1. Only ADMIN can create products (customer rejected with 403)
        mockMvc.perform(post("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isForbidden());

        MvcResult prodRes = mockMvc.perform(post("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.soldByWorkshop").value(true))
                .andExpect(jsonPath("$.data.hasVerifiedFitment").value(true))
                .andReturn();
        String productId = objectMapper.readTree(prodRes.getResponse().getContentAsString())
                .get("data").get("id").asText();
        createdProductIds.add(productId);

        // 2. Vehicle compatibility filter must match verified fitment only
        mockMvc.perform(get("/api/v1/products")
                        .param("search", uniqueSku)
                        .param("brand", "Honda")
                        .param("model", "Civic")
                        .param("year", "2022")
                        .param("fuelType", "Petrol"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/api/v1/products")
                        .param("search", uniqueSku)
                        .param("brand", "Ford")
                        .param("model", "F-150")
                        .param("year", "2022"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Negative stock adjustment must fail
        mockMvc.perform(patch("/api/v1/admin/products/" + productId + "/stock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adjustment\":-10}"))
                .andExpect(status().isBadRequest());

        // 3. Wishlist operations
        mockMvc.perform(post("/api/v1/wishlist/me/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(productId));

        mockMvc.perform(delete("/api/v1/wishlist/me/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // 4. Concurrency test: 2 threads simultaneously attempt to buy 3 units each from stock=4
        String concurrentOrderJson = """
                {
                  "customerName": "P6 Customer",
                  "phone": "+15551112222",
                  "fulfillmentType": "WORKSHOP_PICKUP",
                  "paymentMethod": "CASH_ON_WORKSHOP",
                  "items": [{ "productId": "%s", "quantity": 3 }]
                }
                """.formatted(productId);

        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch goLatch = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<MvcResult> checkoutTask = () -> {
            readyLatch.countDown();
            goLatch.await();
            return mockMvc.perform(post("/api/v1/orders")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(concurrentOrderJson))
                    .andReturn();
        };
        Future<MvcResult> f1 = pool.submit(checkoutTask);
        Future<MvcResult> f2 = pool.submit(checkoutTask);
        readyLatch.await();
        goLatch.countDown();
        MvcResult r1 = f1.get();
        MvcResult r2 = f2.get();
        pool.shutdown();

        int s1 = r1.getResponse().getStatus();
        int s2 = r2.getResponse().getStatus();
        assertThat(List.of(s1, s2)).containsExactlyInAnyOrder(201, 409);

        MvcResult successRes = (s1 == 201) ? r1 : r2;
        String cashOrderId = objectMapper.readTree(successRes.getResponse().getContentAsString())
                .get("data").get("order").get("id").asText();
        createdOrderIds.add(cashOrderId);

        // Remaining stock must be 1 (4 - 3)
        mockMvc.perform(get("/api/v1/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockQuantity").value(1));

        // 5. Snapshot immutability: Admin raises price to 199.00, past order keeps 100.00 unitPrice
        String updateBody = """
                {
                  "sku": "%s",
                  "name": "Brembo Ceramic Pad Kit V2",
                  "category": "Brake Parts",
                  "brand": "AutoCare Workshop OEM",
                  "summary": "Updated summary",
                  "price": 199.00,
                  "stockQuantity": 3,
                  "active": true,
                  "universalFit": false,
                  "compatibleVehicles": [
                    { "brand": "Honda", "model": "Civic", "yearFrom": 2018, "yearTo": 2024, "fuelType": "Petrol" }
                  ]
                }
                """.formatted(uniqueSku);
        mockMvc.perform(put("/api/v1/admin/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/orders/me/" + cashOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].productName").value("Brembo Ceramic Pad Kit"))
                .andExpect(jsonPath("$.data.items[0].unitPrice").value(100.00));

        // Cancel cash order -> restores 3 units (3 + 3 = 6)
        mockMvc.perform(patch("/api/v1/orders/me/" + cashOrderId + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockQuantity").value(6));

        // 6. Razorpay checkout + signature verification (reject tampered, accept valid HMAC-SHA256)
        String rzpCheckoutJson = """
                {
                  "customerName": "P6 Customer",
                  "phone": "+15551112222",
                  "fulfillmentType": "DELIVERY",
                  "shippingAddress": "99 Parts St",
                  "shippingCity": "Austin",
                  "postalCode": "78701",
                  "paymentMethod": "RAZORPAY",
                  "items": [{ "productId": "%s", "quantity": 2 }]
                }
                """.formatted(productId);

        MvcResult rzpOrderRes = mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rzpCheckoutJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.order.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.razorpayOrder.razorpayOrderId").isNotEmpty())
                .andReturn();
        JsonNode rzpData = objectMapper.readTree(rzpOrderRes.getResponse().getContentAsString()).get("data");
        String rzpOrderDbId = rzpData.get("order").get("id").asText();
        String rzpGatewayOrderId = rzpData.get("razorpayOrder").get("razorpayOrderId").asText();
        createdOrderIds.add(rzpOrderDbId);

        // Tampered signature must fail with 400
        mockMvc.perform(post("/api/v1/payments/razorpay/verify")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderId": "%s",
                                  "razorpayOrderId": "%s",
                                  "razorpayPaymentId": "pay_forged_123",
                                  "razorpaySignature": "0000deadbeef"
                                }
                                """.formatted(rzpOrderDbId, rzpGatewayOrderId)))
                .andExpect(status().isBadRequest());

        // Valid HMAC-SHA256 signature succeeds
        String rzpPayId = "pay_verified_999";
        String validSig = razorpayGatewayService.generateTestSignatureForNonProd(rzpGatewayOrderId, rzpPayId);
        mockMvc.perform(post("/api/v1/payments/razorpay/verify")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderId": "%s",
                                  "razorpayOrderId": "%s",
                                  "razorpayPaymentId": "%s",
                                  "razorpaySignature": "%s"
                                }
                                """.formatted(rzpOrderDbId, rzpGatewayOrderId, rzpPayId, validSig)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));

        // Product referencing active order cannot be hard-deleted (409 Conflict)
        mockMvc.perform(delete("/api/v1/admin/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Admin delivers -> Customer requests return -> Admin refunds with restock=true
        mockMvc.perform(patch("/api/v1/admin/orders/" + rzpOrderDbId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\",\"markCashPaid\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERED"));

        mockMvc.perform(post("/api/v1/orders/me/" + rzpOrderDbId + "/return")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Ordered wrong caliper bracket size\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RETURN_REQUESTED"));

        mockMvc.perform(post("/api/v1/admin/orders/" + rzpOrderDbId + "/refund")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restockItems\":true,\"refundNotes\":\"Sealed return verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REFUNDED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("REFUNDED"));

        Payment paymentRecord = paymentRepository.findByOrderId(rzpOrderDbId).orElseThrow();
        assertThat(paymentRecord.getStatus()).isEqualTo(PaymentStatus.REFUNDED);

        // Stock restored back to 6 after refund restock
        mockMvc.perform(get("/api/v1/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockQuantity").value(6));

        // Stock movement history recorded all transitions
        mockMvc.perform(get("/api/v1/admin/products/" + productId + "/stock-movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)));
    }

    private User createTestUser(String name, String email, Role role) {
        createdUserEmails.add(email);
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPhone("+15550007777");
        user.setPasswordHash(passwordEncoder.encode("Pass#12345"));
        user.setRole(role);
        user.setActive(true);
        return userRepository.save(user);
    }

    private String login(String endpoint, String email) throws Exception {
        MvcResult res = mockMvc.perform(post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Pass#12345\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("data").get("token").asText();
    }
}
