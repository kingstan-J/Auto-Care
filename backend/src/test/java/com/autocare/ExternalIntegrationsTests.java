package com.autocare;

import com.autocare.auth.model.PasswordResetToken;
import com.autocare.auth.repository.PasswordResetTokenRepository;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.config.AppProperties;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.customer.service.CustomerService;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.invoice.model.Invoice;
import com.autocare.invoice.model.InvoiceLineItem;
import com.autocare.invoice.model.InvoicePaymentStatus;
import com.autocare.invoice.repository.InvoiceRepository;
import com.autocare.location.repository.RoadsideAssistanceRepository;
import com.autocare.notification.model.NotificationDelivery;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.repository.NotificationDeliveryRepository;
import com.autocare.notification.repository.NotificationRepository;
import com.autocare.notification.service.EmailNotificationService;
import com.autocare.notification.service.WhatsappNotificationService;
import com.autocare.payment.model.Payment;
import com.autocare.payment.model.PaymentStatus;
import com.autocare.payment.repository.PaymentRepository;
import com.autocare.payment.repository.ProcessedWebhookEventRepository;
import com.autocare.payment.service.RazorpayGatewayService;
import com.autocare.service.model.WorkshopService;
import com.autocare.service.repository.WorkshopServiceRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.repository.VehicleRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ExternalIntegrationsTests {

    private static HttpServer externalMockServer;
    private static int mockPort;
    private static final AtomicReference<String> lastWhatsappBody = new AtomicReference<>();
    private static final AtomicReference<String> lastWhatsappAuth = new AtomicReference<>();
    private static final AtomicBoolean whatsappShouldFail = new AtomicBoolean(false);
    private static final AtomicReference<String> lastCloudinaryMultipart = new AtomicReference<>();
    private static final AtomicReference<String> lastRazorpayAuth = new AtomicReference<>();

    @BeforeAll
    static void startExternalMockServer() throws IOException {
        externalMockServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        mockPort = externalMockServer.getAddress().getPort();

        externalMockServer.createContext("/whatsapp/v21.0/test-wa-phone-id/messages", exchange -> {
            byte[] reqBytes = exchange.getRequestBody().readAllBytes();
            lastWhatsappBody.set(new String(reqBytes, StandardCharsets.UTF_8));
            lastWhatsappAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));

            if (whatsappShouldFail.get()) {
                byte[] err = "{\"error\":{\"message\":\"Meta Graph temporary outage\"}}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(500, err.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(err);
                }
                return;
            }
            byte[] ok = "{\"messaging_product\":\"whatsapp\",\"messages\":[{\"id\":\"wamid.test.987654\"}]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, ok.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(ok);
            }
        });

        externalMockServer.createContext("/cloudinary/v1_1/test-cloud-name/image/upload", exchange -> {
            byte[] reqBytes = exchange.getRequestBody().readAllBytes();
            lastCloudinaryMultipart.set(new String(reqBytes, StandardCharsets.UTF_8));
            byte[] ok = ("{\"secure_url\":\"https://res.cloudinary.com/test-cloud-name/image/upload/v1/autocare/repairs/sample.png\"}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, ok.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(ok);
            }
        });

        externalMockServer.createContext("/razorpay/payments/", exchange -> {
            lastRazorpayAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            String path = exchange.getRequestURI().getPath();
            byte[] body;
            if (path.endsWith("/refund")) {
                body = "{\"id\":\"rfnd_live_mock_001\",\"status\":\"processed\"}".getBytes(StandardCharsets.UTF_8);
            } else {
                body = "{\"id\":\"pay_live_mock_001\",\"status\":\"captured\"}".getBytes(StandardCharsets.UTF_8);
            }
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });

        externalMockServer.start();
    }

    @AfterAll
    static void stopExternalMockServer() {
        if (externalMockServer != null) {
            externalMockServer.stop(0);
        }
    }

    @DynamicPropertySource
    static void overrideIntegrationProps(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> "dGVzdC1zZWNyZXQta2V5LWZvci1hdXRvY2FyZS1qd3QtdGVzdGluZy0yNTYtYml0cw==");
        registry.add("app.jwt.expiration-ms", () -> "3600000");
        registry.add("app.google-maps.latitude", () -> "37.7812");
        registry.add("app.google-maps.longitude", () -> "-122.4089");
        registry.add("app.google-maps.place-label", () -> "AutoCare Hub SF");
        registry.add("app.whatsapp.enabled", () -> "true");
        registry.add("app.whatsapp.api-base-url", () -> "http://127.0.0.1:" + mockPort + "/whatsapp");
        registry.add("app.whatsapp.api-version", () -> "v21.0");
        registry.add("app.whatsapp.phone-number-id", () -> "test-wa-phone-id");
        registry.add("app.whatsapp.access-token", () -> "test-wa-bearer-secret");
        registry.add("app.razorpay.webhook-secret", () -> "test-rzp-webhook-secret-123");
        registry.add("app.razorpay.api-base-url", () -> "http://127.0.0.1:" + mockPort + "/razorpay");
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AppProperties appProperties;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private CustomerService customerService;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private ServiceDepartmentRepository departmentRepository;
    @Autowired private WorkshopServiceRepository serviceRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private ProcessedWebhookEventRepository webhookRepository;
    @Autowired private RoadsideAssistanceRepository roadsideRepository;
    @Autowired private PasswordResetTokenRepository resetTokenRepository;
    @Autowired private NotificationDeliveryRepository deliveryRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private WhatsappNotificationService whatsappService;
    @Autowired private EmailNotificationService emailService;
    @Autowired private RazorpayGatewayService razorpayGatewayService;
    @Autowired private PasswordEncoder passwordEncoder;

    private final List<String> createdUserEmails = new ArrayList<>();
    private final List<String> createdUserIds = new ArrayList<>();
    private final List<String> createdDeptIds = new ArrayList<>();
    private final List<String> createdServiceIds = new ArrayList<>();
    private final List<String> createdVehicleIds = new ArrayList<>();
    private final List<String> createdBookingIds = new ArrayList<>();
    private final List<String> createdInvoiceIds = new ArrayList<>();
    private final List<String> createdWebhookKeys = new ArrayList<>();
    private final List<String> createdDeliveryIds = new ArrayList<>();

    private String adminToken;
    private String customerToken;
    private String customerId;
    private User customerUser;
    private Vehicle testVehicle;
    private WorkshopService testService;

    @BeforeEach
    void setup() throws Exception {
        cleanup();
        whatsappShouldFail.set(false);
        lastWhatsappBody.set(null);
        lastWhatsappAuth.set(null);
        lastCloudinaryMultipart.set(null);
        lastRazorpayAuth.set(null);

        User admin = createTestUser("P8 Admin", "p8-admin@autocare.local", Role.ADMIN, "+15550001001");
        customerUser = createTestUser("P8 Customer", "p8-cust@autocare.local", Role.CUSTOMER, "+15550002002");
        customerId = customerUser.getId();
        customerService.createProfileForUser(customerId, "700 Integration Blvd", "San Francisco");

        adminToken = login("/api/v1/auth/admin/login", admin.getEmail(), "TestPass#123");
        customerToken = login("/api/v1/auth/login", customerUser.getEmail(), "TestPass#123");

        ServiceDepartment dept = new ServiceDepartment();
        dept.setName("P8 Diagnostics Dept");
        dept.setSlug("p8-diagnostics-dept-" + System.nanoTime());
        dept.setDescription("Diagnostics");
        dept.setActive(true);
        dept = departmentRepository.save(dept);
        createdDeptIds.add(dept.getId());

        WorkshopService svc = new WorkshopService();
        svc.setDepartmentId(dept.getId());
        svc.setName("P8 Brake Inspection");
        svc.setSlug("p8-brake-inspection-" + System.nanoTime());
        svc.setDescription("Check brakes");
        svc.setBasePrice(new BigDecimal("120.00"));
        svc.setEstimatedDurationMinutes(45);
        svc.setActive(true);
        testService = serviceRepository.save(svc);
        createdServiceIds.add(testService.getId());

        Vehicle v = new Vehicle();
        v.setCustomerId(customerId);
        v.setBrand("Honda");
        v.setModel("Civic");
        v.setManufacturingYear(2022);
        v.setRegistrationNumber("P8-" + (System.nanoTime() % 100000));
        v.setFuelType("Petrol");
        v.setTransmissionType("Automatic");
        v.setKilometresDriven(22000);
        testVehicle = vehicleRepository.save(v);
        createdVehicleIds.add(testVehicle.getId());
    }

    @AfterEach
    void cleanup() {
        for (String invId : createdInvoiceIds) {
            paymentRepository.findByInvoiceId(invId).ifPresent(paymentRepository::delete);
            invoiceRepository.deleteById(invId);
        }
        createdInvoiceIds.clear();

        for (String bookingId : createdBookingIds) {
            bookingRepository.deleteById(bookingId);
        }
        createdBookingIds.clear();

        for (String vId : createdVehicleIds) {
            vehicleRepository.deleteById(vId);
        }
        createdVehicleIds.clear();

        for (String sId : createdServiceIds) {
            serviceRepository.deleteById(sId);
        }
        createdServiceIds.clear();

        for (String dId : createdDeptIds) {
            departmentRepository.deleteById(dId);
        }
        createdDeptIds.clear();

        roadsideRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).forEach(roadsideRepository::delete);
        for (String key : createdWebhookKeys) {
            webhookRepository.deleteAll(webhookRepository.findAll().stream()
                    .filter(w -> key.equals(w.getEventKey())).toList());
        }
        createdWebhookKeys.clear();

        for (String id : createdDeliveryIds) {
            deliveryRepository.deleteById(id);
        }
        createdDeliveryIds.clear();

        for (String uid : createdUserIds) {
            resetTokenRepository.deleteAll(resetTokenRepository.findAll().stream()
                    .filter(t -> uid.equals(t.getUserId())).toList());
            deliveryRepository.deleteAll(deliveryRepository.findAll().stream()
                    .filter(d -> d.getEventKey() != null && d.getEventKey().contains(uid)).toList());
            notificationRepository.deleteAll(notificationRepository.findAllByUserIdOrderByCreatedAtDesc(uid));
            customerRepository.findByUserId(uid).ifPresent(customerRepository::delete);
            userRepository.deleteById(uid);
        }
        createdUserIds.clear();
        for (String email : createdUserEmails) {
            deliveryRepository.deleteAll(deliveryRepository.findAll().stream()
                    .filter(d -> email.equalsIgnoreCase(d.getRecipient())).toList());
            userRepository.findByEmailIgnoreCase(email).ifPresent(userRepository::delete);
        }
        createdUserEmails.clear();
    }

    @Test
    void googleMapsLocationConfigBookingPickupAndRoadsideAssistanceWorkflow() throws Exception {
        mockMvc.perform(get("/api/v1/public/location-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.latitude").value(37.7812))
                .andExpect(jsonPath("$.data.longitude").value(-122.4089))
                .andExpect(jsonPath("$.data.placeLabel").value("AutoCare Hub SF"))
                .andExpect(jsonPath("$.data.directionsUrl")
                        .value("https://www.google.com/maps/dir/?api=1&destination=37.781200,-122.408900"))
                .andExpect(jsonPath("$.data.serviceLocations[0].name").value("AutoCare Automotive Workshop"));

        // Invalid booking latitude rejected
        String badBookingJson = """
                {
                  "vehicleId": "%s",
                  "serviceIds": ["%s"],
                  "scheduledDate": "%s",
                  "timeSlot": "09:00 AM",
                  "customerComplaints": "Vibration",
                  "inspectionRequested": false,
                  "pickupAddress": "Bad coords",
                  "pickupLatitude": 190.5,
                  "pickupLongitude": -122.4
                }
                """.formatted(testVehicle.getId(), testService.getId(), LocalDate.now().plusDays(1));
        mockMvc.perform(post("/api/v1/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBookingJson))
                .andExpect(status().isBadRequest());

        // Valid booking with pickup location
        String okBookingJson = """
                {
                  "vehicleId": "%s",
                  "serviceIds": ["%s"],
                  "scheduledDate": "%s",
                  "timeSlot": "09:00 AM",
                  "customerComplaints": "Front rattle",
                  "inspectionRequested": false,
                  "pickupAddress": "200 Market St, SF",
                  "pickupLatitude": 37.7897,
                  "pickupLongitude": -122.4014
                }
                """.formatted(testVehicle.getId(), testService.getId(), LocalDate.now().plusDays(1));
        MvcResult bookRes = mockMvc.perform(post("/api/v1/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(okBookingJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.pickupAddress").value("200 Market St, SF"))
                .andExpect(jsonPath("$.data.pickupLatitude").value(37.7897))
                .andReturn();
        createdBookingIds.add(objectMapper.readTree(bookRes.getResponse().getContentAsString())
                .path("data").path("id").asText());

        // Customer shares roadside assistance pin
        String roadsideJson = """
                {
                  "vehicleId": "%s",
                  "issueDescription": "Alternator failure near Bay Bridge",
                  "locationLabel": "Bay Bridge Westbound Shoulder",
                  "latitude": 37.7983,
                  "longitude": -122.3778
                }
                """.formatted(testVehicle.getId());
        MvcResult rsaRes = mockMvc.perform(post("/api/v1/roadside/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roadsideJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.googleMapsUrl")
                        .value("https://www.google.com/maps?q=37.798300,-122.377800"))
                .andExpect(jsonPath("$.data.status").value("REQUESTED"))
                .andReturn();
        String rsaId = objectMapper.readTree(rsaRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Admin dispatches roadside request
        mockMvc.perform(patch("/api/v1/admin/roadside/" + rsaId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"EN_ROUTE\",\"assignedNote\":\"Recovery truck ETA 15 mins\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EN_ROUTE"))
                .andExpect(jsonPath("$.data.dispatchedAt").isNotEmpty());
    }

    @Test
    void whatsappCloudApiDispatchDeduplicationAndGracefulFailure() {
        boolean sent = whatsappService.sendForNotification(
                customerId,
                NotificationType.BOOKING_CONFIRMATION,
                "Booking Confirmed",
                "Your Civic appointment is confirmed",
                "ref-wa-001"
        );
        assertThat(sent).isTrue();
        assertThat(lastWhatsappAuth.get()).isEqualTo("Bearer test-wa-bearer-secret");
        assertThat(lastWhatsappBody.get()).contains("\"messaging_product\":\"whatsapp\"");
        assertThat(lastWhatsappBody.get()).contains("\"to\":\"15550002002\"");

        NotificationDelivery savedDelivery = deliveryRepository
                .findByChannelAndEventKey("WHATSAPP", "BOOKING_CONFIRMATION:ref-wa-001")
                .orElseThrow();
        createdDeliveryIds.add(savedDelivery.getId());
        assertThat(savedDelivery.getStatus()).isEqualTo("SENT");
        assertThat(savedDelivery.getExternalMessageId()).isEqualTo("wamid.test.987654");

        // Duplicate eventKey skipped
        lastWhatsappBody.set(null);
        boolean duplicate = whatsappService.sendForNotification(
                customerId,
                NotificationType.BOOKING_CONFIRMATION,
                "Booking Confirmed",
                "Duplicate message",
                "ref-wa-001"
        );
        assertThat(duplicate).isFalse();
        assertThat(lastWhatsappBody.get()).isNull();

        // Remote 500 error handled gracefully and recorded as FAILED
        whatsappShouldFail.set(true);
        boolean failedCall = whatsappService.sendForNotification(
                customerId,
                NotificationType.VEHICLE_READY,
                "Vehicle Ready",
                "Ready for pickup",
                "ref-wa-fail-500"
        );
        assertThat(failedCall).isFalse();
        NotificationDelivery failedRow = deliveryRepository
                .findByChannelAndEventKey("WHATSAPP", "VEHICLE_READY:ref-wa-fail-500")
                .orElseThrow();
        createdDeliveryIds.add(failedRow.getId());
        assertThat(failedRow.getStatus()).isEqualTo("FAILED");
        assertThat(failedRow.getErrorSummary()).contains("500");
    }

    @Test
    void cloudinarySignedUploadValidationAndRemoteMultipartVerification() throws Exception {
        // Invalid MIME/extension rejected
        MockMultipartFile pdfFile = new MockMultipartFile(
                "file", "doc.pdf", "application/pdf", "%PDF-1.4 test".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/uploads/images")
                        .file(pdfFile)
                        .param("folder", "repairs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Disallowed folder rejected
        byte[] validPng = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile pngFile = new MockMultipartFile("file", "repair.png", "image/png", validPng);
        mockMvc.perform(multipart("/api/v1/uploads/images")
                        .file(pngFile)
                        .param("folder", "private-secrets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Valid upload hits mock Cloudinary endpoint with SHA-1 signature & returns secure_url
        AppProperties.Cloudinary cfg = appProperties.getCloudinary();
        String prevCloud = cfg.getCloudName();
        String prevKey = cfg.getApiKey();
        String prevSecret = cfg.getApiSecret();
        String prevBase = cfg.getUploadBaseUrl();
        try {
            cfg.setCloudName("test-cloud-name");
            cfg.setApiKey("test-cld-key");
            cfg.setApiSecret("test-cld-secret");
            cfg.setUploadBaseUrl("http://127.0.0.1:" + mockPort + "/cloudinary/v1_1");

            mockMvc.perform(multipart("/api/v1/uploads/images")
                            .file(pngFile)
                            .param("folder", "repairs")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.url")
                            .value("https://res.cloudinary.com/test-cloud-name/image/upload/v1/autocare/repairs/sample.png"));

            String body = lastCloudinaryMultipart.get();
            assertThat(body).contains("name=\"folder\"\r\n\r\nautocare/repairs");
            assertThat(body).contains("name=\"api_key\"\r\n\r\ntest-cld-key");
            assertThat(body).contains("name=\"signature\"");
        } finally {
            cfg.setCloudName(prevCloud);
            cfg.setApiKey(prevKey);
            cfg.setApiSecret(prevSecret);
            cfg.setUploadBaseUrl(prevBase);
        }
    }

    @Test
    void razorpayInvoiceOnlineVerificationWebhookIdempotencyAndGatewayCalls() throws Exception {
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber("INV-P8-" + System.nanoTime());
        invoice.setJobCardId("64b000000000000000000001");
        invoice.setCustomerId(customerId);
        invoice.setCustomerName(customerUser.getFullName());
        invoice.setCustomerEmail(customerUser.getEmail());
        invoice.setVehicleSummary("2022 Honda Civic");
        invoice.setRegistrationNumber(testVehicle.getRegistrationNumber());
        invoice.setWorkshopName("AutoCare");
        invoice.setLineItems(List.of(new InvoiceLineItem("Brake Check", "SERVICE", 1,
                new BigDecimal("120.00"))));
        invoice.setLabourCharges(new BigDecimal("120.00"));
        invoice.setSubtotal(new BigDecimal("120.00"));
        invoice.setTaxRatePercent(new BigDecimal("10.00"));
        invoice.setTaxAmount(new BigDecimal("12.00"));
        invoice.setFinalAmount(new BigDecimal("132.00"));
        invoice.setPaymentStatus(InvoicePaymentStatus.UNPAID);
        invoice.setIssuedAt(Instant.now());
        invoice = invoiceRepository.save(invoice);
        createdInvoiceIds.add(invoice.getId());

        // Step 1: Customer creates Razorpay order for invoice
        MvcResult initRes = mockMvc.perform(post("/api/v1/invoices/me/" + invoice.getId() + "/razorpay/order")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.razorpayOrderId").isNotEmpty())
                .andReturn();
        String rzpOrderId = objectMapper.readTree(initRes.getResponse().getContentAsString())
                .path("data").path("razorpayOrderId").asText();

        // Step 2: Tampered verification signature rejected
        mockMvc.perform(post("/api/v1/payments/razorpay/verify-invoice")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderId": "%s",
                                  "razorpayOrderId": "%s",
                                  "razorpayPaymentId": "pay_tampered_1",
                                  "razorpaySignature": "deadbeef"
                                }
                                """.formatted(invoice.getId(), rzpOrderId)))
                .andExpect(status().isBadRequest());

        // Step 3: Webhook with invalid X-Razorpay-Signature rejected
        String capturedPayload = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_wh_captured_001",
                        "order_id": "%s",
                        "status": "captured"
                      }
                    }
                  }
                }
                """.formatted(rzpOrderId);
        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .header("X-Razorpay-Signature", "invalid-hmac")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(capturedPayload))
                .andExpect(status().isBadRequest());

        // Step 4: Valid payment.captured webhook reconciles invoice
        String validWhSig = razorpayGatewayService.computeWebhookSignatureForNonProd(capturedPayload);
        createdWebhookKeys.add("evt_p8_cap_001");
        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .header("X-Razorpay-Signature", validWhSig)
                        .header("x-razorpay-event-id", "evt_p8_cap_001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(capturedPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outcome").value("INVOICE_RECONCILED"));

        Invoice paidInv = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(paidInv.getPaymentStatus()).isEqualTo(InvoicePaymentStatus.PAID);

        // Step 5: Duplicate webhook ignored idempotently
        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .header("X-Razorpay-Signature", validWhSig)
                        .header("x-razorpay-event-id", "evt_p8_cap_001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(capturedPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DUPLICATE_IGNORED"));

        // Step 6: refund.processed webhook marks Payment REFUNDED using findByRazorpayPaymentId
        String refundPayload = """
                {
                  "event": "refund.processed",
                  "payload": {
                    "refund": {
                      "entity": {
                        "id": "rfnd_wh_001",
                        "payment_id": "pay_wh_captured_001"
                      }
                    }
                  }
                }
                """;
        String refundSig = razorpayGatewayService.computeWebhookSignatureForNonProd(refundPayload);
        createdWebhookKeys.add("evt_p8_ref_001");
        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .header("X-Razorpay-Signature", refundSig)
                        .header("x-razorpay-event-id", "evt_p8_ref_001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refundPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outcome").value("REFUND_RECONCILED"));

        Payment refundedPay = paymentRepository.findByRazorpayPaymentId("pay_wh_captured_001").orElseThrow();
        assertThat(refundedPay.getStatus()).isEqualTo(PaymentStatus.REFUNDED);

        // Step 7: Live gateway HTTP calls for status lookup and refund initiation
        AppProperties.Razorpay rzpCfg = appProperties.getRazorpay();
        String prevKeyId = rzpCfg.getKeyId();
        String prevKeySecret = rzpCfg.getKeySecret();
        try {
            rzpCfg.setKeyId("rzp_test_live_mock");
            rzpCfg.setKeySecret("rzp_secret_live_mock");

            mockMvc.perform(get("/api/v1/payments/razorpay/status/pay_live_mock_001")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.gatewayStatus").value("captured"));
            assertThat(lastRazorpayAuth.get()).startsWith("Basic ");

            String refundId = razorpayGatewayService.initiateGatewayRefund(
                    "pay_live_mock_001", new BigDecimal("50.00"), "Test refund");
            assertThat(refundId).isEqualTo("rfnd_live_mock_001");
        } finally {
            rzpCfg.setKeyId(prevKeyId);
            rzpCfg.setKeySecret(prevKeySecret);
        }
    }

    @Test
    void passwordResetTokenHashingExpiryAndEmailDeliveryDeduplication() throws Exception {
        // Forgot password requests store SHA-256 hash only & create deduplicated EMAIL delivery row
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + customerUser.getEmail() + "\"}"))
                .andExpect(status().isOk());

        List<PasswordResetToken> tokens = resetTokenRepository.findAll().stream()
                .filter(t -> customerId.equals(t.getUserId()))
                .toList();
        assertThat(tokens).hasSize(1);
        PasswordResetToken stored = tokens.get(0);
        assertThat(stored.getTokenHash()).hasSize(64);
        assertThat(stored.isUsed()).isFalse();

        // Direct known raw token hash allows end-to-end reset verification
        String knownRawToken = "known-reset-token-for-integration-test";
        stored.setTokenHash(sha256Hex(knownRawToken));
        resetTokenRepository.save(stored);

        // Invalid token rejected
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"wrong-token\",\"newPassword\":\"NewSecret#999\"}"))
                .andExpect(status().isBadRequest());

        // Valid reset succeeds and bumps tokenVersion so old JWT becomes unauthorized
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + knownRawToken + "\",\"newPassword\":\"NewSecret#999\"}"))
                .andExpect(status().isOk());

        // Old token invalidated via tokenVersion bump
        mockMvc.perform(get("/api/v1/vehicles/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isUnauthorized());

        // New password works
        String freshToken = login("/api/v1/auth/login", customerUser.getEmail(), "NewSecret#999");
        assertThat(freshToken).isNotBlank();

        // Email deduplication via NotificationDelivery unique (channel, eventKey)
        emailService.sendRegistrationConfirmation(customerUser);
        emailService.sendRegistrationConfirmation(customerUser);
        long regEmailCount = deliveryRepository.findAll().stream()
                .filter(d -> "EMAIL".equals(d.getChannel())
                        && ("REGISTRATION:" + customerId).equals(d.getEventKey()))
                .count();
        assertThat(regEmailCount).isEqualTo(1L);
    }

    private User createTestUser(String fullName, String email, Role role, String phone) {
        createdUserEmails.add(email);
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode("TestPass#123"));
        user.setRole(role);
        user.setActive(true);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());
        return saved;
    }

    private String login(String endpoint, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("token").asText();
    }

    private String sha256Hex(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
    }
}
