package com.autocare;

import com.autocare.ai.damage.repository.DamageAssessmentRepository;
import com.autocare.askmechanic.repository.MechanicQuestionRepository;
import com.autocare.config.AppProperties;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.customer.service.CustomerService;
import com.autocare.fuel.repository.FuelLogRepository;
import com.autocare.invoice.model.Invoice;
import com.autocare.invoice.model.InvoicePaymentStatus;
import com.autocare.invoice.repository.InvoiceRepository;
import com.autocare.invoice.service.InvoiceService;
import com.autocare.knowledge.repository.KnowledgeArticleRepository;
import com.autocare.location.repository.RoadsideAssistanceRepository;
import com.autocare.loyalty.repository.LoyaltyAccountRepository;
import com.autocare.loyalty.repository.LoyaltyTransactionRepository;
import com.autocare.loyalty.repository.RewardRedemptionRepository;
import com.autocare.loyalty.service.LoyaltyService;
import com.autocare.maintenance.repository.MaintenanceReminderRepository;
import com.autocare.notification.repository.NotificationRepository;
import com.autocare.payment.model.PaymentMethod;
import com.autocare.payment.repository.PaymentRepository;
import com.autocare.product.model.Product;
import com.autocare.product.model.ProductCategory;
import com.autocare.product.repository.ProductRepository;
import com.autocare.usedcar.model.UsedCarListing;
import com.autocare.usedcar.model.UsedCarListingStatus;
import com.autocare.usedcar.repository.UsedCarListingRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.autocare.vault.repository.VehicleDocumentRepository;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Phase9AdvancedFeaturesIntegrationTests {

    private static HttpServer aiMockServer;
    private static int mockPort;

    @BeforeAll
    static void startMockAiServer() throws IOException {
        aiMockServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        mockPort = aiMockServer.getAddress().getPort();

        aiMockServer.createContext("/cv/damage", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] ok = """
                    {
                      "summary": "Detected surface scuff on rear bumper and shallow dent on left fender.",
                      "findings": [
                        {
                          "damageType": "SCRATCH",
                          "panelLocation": "Rear Bumper",
                          "description": "Clear-coat horizontal scuff mark",
                          "confidence": 0.91,
                          "severity": "LOW",
                          "boundingBox": "120,240,310,295"
                        },
                        {
                          "damageType": "DENT",
                          "panelLocation": "Front Left Fender",
                          "description": "Shallow panel indentation near wheel arch",
                          "confidence": 0.84,
                          "severity": "MODERATE"
                        }
                      ]
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, ok.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(ok);
            }
        });

        aiMockServer.createContext("/ml/estimate", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] ok = """
                    {
                      "approximateMinPrice": 15200,
                      "approximateMaxPrice": 16900,
                      "approximateMidPrice": 16050,
                      "currency": "INR",
                      "comparableCount": 148,
                      "confidenceNote": "Approximate valuation produced by XGBoost pricing microservice."
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, ok.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(ok);
            }
        });

        aiMockServer.start();
    }

    @AfterAll
    static void stopMockAiServer() {
        if (aiMockServer != null) {
            aiMockServer.stop(0);
        }
    }

    @DynamicPropertySource
    static void configureTestProps(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> "dGVzdC1zZWNyZXQta2V5LWZvci1hdXRvY2FyZS1qd3QtdGVzdGluZy0yNTYtYml0cw==");
        registry.add("app.jwt.expiration-ms", () -> "3600000");
        registry.add("app.vault.dir", () -> "target/test-private-vault");
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AppProperties appProperties;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private CustomerService customerService;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private DamageAssessmentRepository damageRepository;
    @Autowired private UsedCarListingRepository listingRepository;
    @Autowired private FuelLogRepository fuelLogRepository;
    @Autowired private MaintenanceReminderRepository reminderRepository;
    @Autowired private VehicleDocumentRepository documentRepository;
    @Autowired private LoyaltyAccountRepository loyaltyAccountRepository;
    @Autowired private LoyaltyTransactionRepository loyaltyTransactionRepository;
    @Autowired private RewardRedemptionRepository redemptionRepository;
    @Autowired private LoyaltyService loyaltyService;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private InvoiceService invoiceService;
    @Autowired private ProductRepository productRepository;
    @Autowired private RoadsideAssistanceRepository roadsideRepository;
    @Autowired private KnowledgeArticleRepository knowledgeRepository;
    @Autowired private MechanicQuestionRepository questionRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private final List<String> createdUserIds = new ArrayList<>();
    private final List<String> createdUserEmails = new ArrayList<>();
    private final List<String> createdListingIds = new ArrayList<>();
    private final List<String> createdArticleIds = new ArrayList<>();
    private final List<String> createdProductIds = new ArrayList<>();
    private final List<String> createdInvoiceIds = new ArrayList<>();

    private User admin;
    private User mechanic;
    private User customer1;
    private User customer2;
    private Vehicle vehicle1;
    private String adminToken;
    private String mechanicToken;
    private String cust1Token;
    private String cust2Token;

    @BeforeEach
    void setup() throws Exception {
        cleanup();
        admin = createUser("P9 Admin", "p9-admin@autocare.local", Role.ADMIN);
        mechanic = createUser("P9 Mech", "p9-mech@autocare.local", Role.MECHANIC);
        customer1 = createUser("P9 Cust1", "p9-cust1@autocare.local", Role.CUSTOMER);
        customer2 = createUser("P9 Cust2", "p9-cust2@autocare.local", Role.CUSTOMER);

        customerService.createProfileForUser(customer1.getId(), "10 Oak Rd", "Denver");
        customerService.createProfileForUser(customer2.getId(), "20 Pine Rd", "Boulder");

        adminToken = login("/api/v1/auth/admin/login", admin.getEmail());
        mechanicToken = login("/api/v1/auth/mechanic/login", mechanic.getEmail());
        cust1Token = login("/api/v1/auth/login", customer1.getEmail());
        cust2Token = login("/api/v1/auth/login", customer2.getEmail());

        Vehicle v = new Vehicle();
        v.setCustomerId(customer1.getId());
        v.setBrand("Toyota");
        v.setModel("Camry");
        v.setManufacturingYear(2021);
        v.setRegistrationNumber("P9-" + (System.nanoTime() % 100000));
        v.setFuelType("Hybrid");
        v.setTransmissionType("Automatic");
        v.setKilometresDriven(25000);
        vehicle1 = vehicleRepository.save(v);
    }

    @AfterEach
    void cleanup() {
        for (String uid : createdUserIds) {
            damageRepository.findAllByCustomerIdOrderByCreatedAtDesc(uid).forEach(damageRepository::delete);
            fuelLogRepository.findAllByCustomerIdOrderByFuelDateDescCreatedAtDesc(uid).forEach(fuelLogRepository::delete);
            reminderRepository.findAllByCustomerIdOrderByNextDueDateAsc(uid).forEach(reminderRepository::delete);
            documentRepository.findAllByCustomerIdOrderByExpiryDateAscCreatedAtDesc(uid).forEach(documentRepository::delete);
            loyaltyTransactionRepository.findAllByCustomerIdOrderByCreatedAtDesc(uid).forEach(loyaltyTransactionRepository::delete);
            redemptionRepository.findAllByCustomerIdOrderByCreatedAtDesc(uid).forEach(redemptionRepository::delete);
            loyaltyAccountRepository.findByCustomerId(uid).ifPresent(loyaltyAccountRepository::delete);
            roadsideRepository.findAllByCustomerIdOrderByCreatedAtDesc(uid).forEach(roadsideRepository::delete);
            questionRepository.findAllByCustomerIdOrderByCreatedAtDesc(uid).forEach(questionRepository::delete);
            vehicleRepository.findAllByCustomerIdOrderByCreatedAtDesc(uid).forEach(vehicleRepository::delete);
            notificationRepository.deleteAll(notificationRepository.findAllByUserIdOrderByCreatedAtDesc(uid));
            customerRepository.findByUserId(uid).ifPresent(customerRepository::delete);
            userRepository.deleteById(uid);
        }
        createdUserIds.clear();

        for (String invId : createdInvoiceIds) {
            paymentRepository.findByInvoiceId(invId).ifPresent(paymentRepository::delete);
            invoiceRepository.deleteById(invId);
        }
        createdInvoiceIds.clear();

        for (String lId : createdListingIds) {
            listingRepository.deleteById(lId);
        }
        createdListingIds.clear();

        for (String aId : createdArticleIds) {
            knowledgeRepository.deleteById(aId);
        }
        createdArticleIds.clear();

        for (String pId : createdProductIds) {
            productRepository.deleteById(pId);
        }
        createdProductIds.clear();

        for (String email : createdUserEmails) {
            userRepository.findByEmailIgnoreCase(email).ifPresent(userRepository::delete);
        }
        createdUserEmails.clear();
    }

    @Test
    void aiVehicleDamageDetectionUsesReplaceableVisionApiAndEnforcesDisclaimer() throws Exception {
        byte[] pngHeader = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile photo = new MockMultipartFile("file", "bumper.png", "image/png", pngHeader);

        // Unconfigured CV provider refuses to invent findings
        mockMvc.perform(multipart("/api/v1/damage-assessments/me")
                        .file(photo)
                        .param("vehicleId", vehicle1.getId())
                        .param("notes", "Rear scratch")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.analysisStatus").value("PROVIDER_NOT_CONFIGURED"))
                .andExpect(jsonPath("$.data.costQuoteGenerated").value(false))
                .andExpect(jsonPath("$.data.detectedAreas.length()").value(0))
                .andExpect(jsonPath("$.data.disclaimer", containsString("cannot reveal hidden mechanical")));

        // Configured replaceable Vision HTTP provider parses SCRATCH + DENT cleanly
        AppProperties.ProviderConfig cfg = appProperties.getAi().getDamage();
        boolean prevEnabled = cfg.isEnabled();
        String prevUrl = cfg.getApiUrl();
        try {
            cfg.setEnabled(true);
            cfg.setApiUrl("http://127.0.0.1:" + mockPort + "/cv/damage");

            mockMvc.perform(multipart("/api/v1/damage-assessments/me")
                            .file(photo)
                            .param("vehicleId", vehicle1.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.analysisStatus").value("ANALYZED"))
                    .andExpect(jsonPath("$.data.costQuoteGenerated").value(false))
                    .andExpect(jsonPath("$.data.detectedAreas[0].damageType").value("SCRATCH"))
                    .andExpect(jsonPath("$.data.detectedAreas[0].panelLocation").value("Rear Bumper"))
                    .andExpect(jsonPath("$.data.detectedAreas[0].confidencePercent").value(91.0))
                    .andExpect(jsonPath("$.data.detectedAreas[1].damageType").value("DENT"));
        } finally {
            cfg.setEnabled(prevEnabled);
            cfg.setApiUrl(prevUrl);
        }
    }

    @Test
    void usedCarPriceEstimatorHonestsModelMissingVsComparablesVsExternalMl() throws Exception {
        String reqBody = """
                {
                  "brand": "P9BrandX",
                  "model": "P9ModelY",
                  "year": 2021,
                  "kilometresDriven": 32000,
                  "fuelType": "Petrol",
                  "transmission": "Automatic",
                  "ownershipCount": 1,
                  "condition": "Good",
                  "location": "Denver"
                }
                """;

        // No ML endpoint & < 3 comparables -> honest MODEL_NOT_CONFIGURED (no fake price!)
        mockMvc.perform(post("/api/v1/used-cars/estimate-price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reqBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("MODEL_NOT_CONFIGURED"))
                .andExpect(jsonPath("$.data.approximateOnly").value(true))
                .andExpect(jsonPath("$.data.approximateMinPrice").value(nullValue()));

        // Seed 3 real comparable listings in MongoDB
        for (int p : List.of(14000, 16000, 18000)) {
            UsedCarListing item = new UsedCarListing();
            item.setListingCode("P9-LST-" + System.nanoTime());
            item.setSellerId(customer1.getId());
            item.setBrand("P9BrandX");
            item.setModel("P9ModelY");
            item.setManufacturingYear(2021);
            item.setExpectedPrice(new BigDecimal(p));
            item.setStatus(UsedCarListingStatus.ACTIVE);
            createdListingIds.add(listingRepository.save(item).getId());
        }

        mockMvc.perform(post("/api/v1/used-cars/estimate-price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reqBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ESTIMATED_FROM_REAL_COMPARABLES"))
                .andExpect(jsonPath("$.data.approximateMinPrice").value(14000.0))
                .andExpect(jsonPath("$.data.approximateMaxPrice").value(18000.0))
                .andExpect(jsonPath("$.data.comparableListingsCount").value(3));

        // Connected external ML model takes priority
        AppProperties.ProviderConfig cfg = appProperties.getAi().getValuation();
        boolean prevEnabled = cfg.isEnabled();
        String prevUrl = cfg.getApiUrl();
        try {
            cfg.setEnabled(true);
            cfg.setApiUrl("http://127.0.0.1:" + mockPort + "/ml/estimate");

            mockMvc.perform(post("/api/v1/used-cars/estimate-price")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(reqBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("ESTIMATED"))
                    .andExpect(jsonPath("$.data.approximateMinPrice").value(15200.0))
                    .andExpect(jsonPath("$.data.approximateMaxPrice").value(16900.0));
        } finally {
            cfg.setEnabled(prevEnabled);
            cfg.setApiUrl(prevUrl);
        }
    }

    @Test
    void fuelMileageCalculatorComputesDistanceKmPerLitreExpenseAndUpdatesVehicle() throws Exception {
        String invalidOdometer = """
                {
                  "vehicleId": "%s",
                  "previousOdometerKm": 500,
                  "currentOdometerKm": 400,
                  "fuelQuantityLitres": 20
                }
                """.formatted(vehicle1.getId());
        mockMvc.perform(post("/api/v1/fuel-logs/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidOdometer))
                .andExpect(status().isBadRequest());

        String validFuel = """
                {
                  "vehicleId": "%s",
                  "previousOdometerKm": 25000,
                  "currentOdometerKm": 25450,
                  "fuelQuantityLitres": 30.0,
                  "fuelPricePerLitre": 1.50,
                  "notes": "Highway fill-up"
                }
                """.formatted(vehicle1.getId());
        mockMvc.perform(post("/api/v1/fuel-logs/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validFuel))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.distanceTravelledKm").value(450))
                .andExpect(jsonPath("$.data.mileageKmPerLitre").value(15.0))
                .andExpect(jsonPath("$.data.totalFuelExpense").value(45.0))
                .andExpect(jsonPath("$.data.expensePerKm").value(0.1));

        mockMvc.perform(get("/api/v1/fuel-logs/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalDistanceKm").value(450))
                .andExpect(jsonPath("$.data.averageMileageKmPerLitre").value(15.0));

        assertThat(vehicleRepository.findById(vehicle1.getId()).orElseThrow().getKilometresDriven())
                .isEqualTo(25450L);
    }

    @Test
    void smartMaintenanceRemindersDefaultsIntervalsOverdueDetectionAndCompletion() throws Exception {
        mockMvc.perform(post("/api/v1/maintenance-reminders/me/defaults/" + vehicle1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.length()").value(6));

        // Create already-overdue reminder based on vehicle mileage (25000 >= 10000 + 10000)
        String overdueJson = """
                {
                  "vehicleId": "%s",
                  "type": "ENGINE_OIL_CHANGE",
                  "title": "Overdue Synthetic Oil Check",
                  "lastServiceOdometerKm": 10000,
                  "intervalKm": 10000,
                  "intervalDays": 180
                }
                """.formatted(vehicle1.getId());
        MvcResult createRes = mockMvc.perform(post("/api/v1/maintenance-reminders/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overdueJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.dueStatus").value("OVERDUE"))
                .andReturn();
        String remId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Mark serviced at 25500 km -> next due 35500 km (UPCOMING)
        mockMvc.perform(patch("/api/v1/maintenance-reminders/me/" + remId + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completedOdometerKm\": 25500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextDueOdometerKm").value(35500))
                .andExpect(jsonPath("$.data.dueStatus").value("UPCOMING"));

        mockMvc.perform(delete("/api/v1/maintenance-reminders/me/" + remId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk());
    }

    @Test
    void vehicleDocumentVaultAuthorizationIsolationExpiryAndDownload() throws Exception {
        byte[] pdfBytes = "%PDF-1.4\nPrivate Vehicle Insurance".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile docFile = new MockMultipartFile("file", "policy.pdf", "application/pdf", pdfBytes);

        MvcResult upRes = mockMvc.perform(multipart("/api/v1/vehicle-documents/me")
                        .file(docFile)
                        .param("vehicleId", vehicle1.getId())
                        .param("category", "INSURANCE")
                        .param("title", "Comprehensive Insurance 2026")
                        .param("expiryDate", LocalDate.now().plusDays(10).toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.expiryStatus").value("EXPIRING_SOON"))
                .andReturn();

        String docId = objectMapper.readTree(upRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Owner downloads private document with nosniff header
        mockMvc.perform(get("/api/v1/vehicle-documents/me/" + docId + "/file")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("policy.pdf")));

        // Another customer CANNOT access Customer 1's private vault document
        mockMvc.perform(get("/api/v1/vehicle-documents/me/" + docId + "/file")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust2Token))
                .andExpect(status().isNotFound());

        // Admin role also rejected from /vehicle-documents/me/** private owner endpoint
        mockMvc.perform(get("/api/v1/vehicle-documents/me/" + docId + "/file")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void loyaltyRewardsIdempotentInvoiceOrderReferralAndAtomicRedemption() throws Exception {
        // Fetch Customer 1 referral code
        MvcResult loyRes = mockMvc.perform(get("/api/v1/loyalty/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andReturn();
        String refCode = objectMapper.readTree(loyRes.getResponse().getContentAsString())
                .path("data").path("referralCode").asText();

        // New customer registers with referral code (+50 for referred, +100 for Customer 1)
        String referredEmail = "p9-referred-" + System.nanoTime() + "@autocare.local";
        createdUserEmails.add(referredEmail);
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Referred Driver",
                                  "email": "%s",
                                  "phone": "+15559990001",
                                  "password": "Password#123",
                                  "address": "1 Referral St",
                                  "city": "Denver",
                                  "referralCode": "%s"
                                }
                                """.formatted(referredEmail, refCode)))
                .andExpect(status().isCreated());
        userRepository.findByEmailIgnoreCase(referredEmail).ifPresent(u -> createdUserIds.add(u.getId()));

        // Create & pay invoice (₹6000 -> +60 pts), then attempt duplicate award -> idempotent!
        Invoice inv = new Invoice();
        inv.setInvoiceNumber("INV-P9-" + System.nanoTime());
        inv.setJobCardId("64b000000000000000000002");
        inv.setCustomerId(customer1.getId());
        inv.setCustomerName(customer1.getFullName());
        inv.setFinalAmount(new BigDecimal("6000.00"));
        inv.setPaymentStatus(InvoicePaymentStatus.UNPAID);
        inv.setIssuedAt(Instant.now());
        inv = invoiceRepository.save(inv);
        createdInvoiceIds.add(inv.getId());

        invoiceService.payInvoice(inv.getId(), admin.getId(), true, PaymentMethod.CARD);
        loyaltyService.awardForPaidInvoice(customer1.getId(), inv.getId(), inv.getInvoiceNumber(), inv.getFinalAmount());

        // Total points = 100 (referral) + 60 (invoice) = 160 pts (never 220!)
        mockMvc.perform(get("/api/v1/loyalty/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.availablePoints").value(160));

        // Redeem 150-pt voucher succeeds (remaining = 10 pts)
        mockMvc.perform(post("/api/v1/loyalty/me/redeem")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rewardCode\":\"REWARD_OIL_15\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.voucherCode", containsString("ACV-")));

        // Second redemption rejected cleanly with 400 (insufficient points)
        mockMvc.perform(post("/api/v1/loyalty/me/redeem")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rewardCode\":\"REWARD_OIL_15\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void roadsideAssistanceCategoriesContactNumberAndAdminDispatch() throws Exception {
        String rsaReq = """
                {
                  "vehicleId": "%s",
                  "breakdownCategory": "TOWING",
                  "contactNumber": "+15553334444",
                  "issueDescription": "Transmission slipping, requires flatbed tow",
                  "locationLabel": "I-70 Exit 259",
                  "latitude": 39.7392,
                  "longitude": -104.9903
                }
                """.formatted(vehicle1.getId());
        MvcResult createRes = mockMvc.perform(post("/api/v1/roadside/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rsaReq))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.breakdownCategory").value("TOWING"))
                .andExpect(jsonPath("$.data.contactNumber").value("+15553334444"))
                .andReturn();
        String reqId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(patch("/api/v1/admin/roadside/" + reqId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISPATCHED\",\"assignedNote\":\"Flatbed truck #4 dispatched\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISPATCHED"));
    }

    @Test
    void knowledgeHubSubmissionModerationAndPublicSearch() throws Exception {
        String subJson = """
                {
                  "title": "How often should hybrid coolant be flushed?",
                  "category": "COMMUNITY_QUESTION",
                  "content": "Looking for maintenance schedule details for hybrid inverter and engine coolant loops.",
                  "tags": ["Hybrid", "Coolant"]
                }
                """;
        MvcResult subRes = mockMvc.perform(post("/api/v1/knowledge/submit")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(subJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.moderationStatus").value("PENDING_MODERATION"))
                .andReturn();
        String articleId = objectMapper.readTree(subRes.getResponse().getContentAsString())
                .path("data").path("id").asText();
        createdArticleIds.add(articleId);

        // Hidden publicly until Admin approves
        mockMvc.perform(get("/api/v1/knowledge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", not(hasItem(articleId))));

        // Admin approves
        mockMvc.perform(patch("/api/v1/admin/knowledge/" + articleId + "/moderate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"moderationStatus\":\"APPROVED\",\"published\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.moderationStatus").value("APPROVED"));

        // Now visible via public search + helpful increments
        mockMvc.perform(get("/api/v1/knowledge").param("search", "hybrid coolant"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(articleId));

        mockMvc.perform(post("/api/v1/knowledge/" + articleId + "/helpful"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.helpfulCount").value(1));
    }

    @Test
    void askMechanicQuestionAttachmentsReplyAndInspectionRequiredFlag() throws Exception {
        String askJson = """
                {
                  "vehicleId": "%s",
                  "subject": "Sweet smell near engine bay",
                  "questionText": "Noticed a faint sweet odor after driving in traffic. Attached photo of reservoir.",
                  "attachmentUrls": ["/uploads/ask-mechanic/sample-coolant.jpg"]
                }
                """.formatted(vehicle1.getId());
        MvcResult qRes = mockMvc.perform(post("/api/v1/ask-mechanic/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(askJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn();
        String questionId = objectMapper.readTree(qRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Customer blocked from mechanic Q&A response endpoint
        mockMvc.perform(get("/api/v1/mechanic-qa/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isForbidden());

        // Mechanic responds flagging in-person inspection required
        mockMvc.perform(post("/api/v1/mechanic-qa/questions/" + questionId + "/reply")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "replyText": "A sweet odor indicates a potential coolant seepage near hose clamps or radiator core. Pressure testing is needed.",
                                  "inspectionRequired": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INSPECTION_RECOMMENDED"))
                .andExpect(jsonPath("$.data.inspectionRequired").value(true))
                .andExpect(jsonPath("$.data.inspectionNotice", containsString("IN-PERSON INSPECTION REQUIRED")));
    }

    @Test
    void garageAnalyticsReturnsStrictRealDatabaseAggregations() throws Exception {
        Product lowProd = new Product();
        lowProd.setSku("P9-LOW-" + System.nanoTime());
        lowProd.setName("P9 Low Stock Sensor");
        lowProd.setCategory(ProductCategory.ELECTRICAL_PARTS);
        lowProd.setPrice(new BigDecimal("49.00"));
        lowProd.setStockQuantity(2);
        lowProd.setActive(true);
        createdProductIds.add(productRepository.save(lowProd).getId());

        // Customer forbidden
        mockMvc.perform(get("/api/v1/admin/analytics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isForbidden());

        // Admin receives live database metrics
        mockMvc.perform(get("/api/v1/admin/analytics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dataSourceNote", containsString("MongoDB collections")))
                .andExpect(jsonPath("$.data.monthlyRevenue.length()").value(6))
                .andExpect(jsonPath("$.data.dailyBookings.length()").value(14))
                .andExpect(jsonPath("$.data.customerGrowth.length()").value(6))
                .andExpect(jsonPath("$.data.stockAlerts[*].sku", hasItem(lowProd.getSku())));
    }

    private User createUser(String name, String email, Role role) {
        createdUserEmails.add(email);
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPhone("+15550009000");
        user.setPasswordHash(passwordEncoder.encode("Pass#12345"));
        user.setRole(role);
        user.setActive(true);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());
        return saved;
    }

    private String login(String endpoint, String email) throws Exception {
        MvcResult res = mockMvc.perform(post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Pass#12345\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.path("data").path("token").asText();
    }
}
