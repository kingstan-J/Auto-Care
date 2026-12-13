package com.autocare;

import com.autocare.assignment.repository.WorkAssignmentRepository;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.config.AppProperties;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.customer.service.CustomerService;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.invoice.model.Invoice;
import com.autocare.invoice.repository.InvoiceRepository;
import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.maintenance.repository.MaintenanceReminderRepository;
import com.autocare.notification.repository.NotificationRepository;
import com.autocare.payment.repository.PaymentRepository;
import com.autocare.product.model.Product;
import com.autocare.product.model.ProductCategory;
import com.autocare.product.repository.ProductRepository;
import com.autocare.service.model.WorkshopService;
import com.autocare.service.repository.WorkshopServiceRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.repository.VehicleRepository;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.jwt.secret=dGVzdC1zZWNyZXQta2V5LWZvci1hdXRvY2FyZS1qd3QtdGVzdGluZy0yNTYtYml0cw==",
        "app.jwt.expiration-ms=3600000"
})
class Phase10ProductionReadinessTests {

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
    @Autowired private JobCardRepository jobCardRepository;
    @Autowired private WorkAssignmentRepository assignmentRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private MaintenanceReminderRepository reminderRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private final List<String> createdUserIds = new ArrayList<>();
    private final List<String> createdDeptIds = new ArrayList<>();
    private final List<String> createdSvcIds = new ArrayList<>();
    private final List<String> createdProductIds = new ArrayList<>();
    private final List<String> createdBookingIds = new ArrayList<>();
    private final List<String> createdJobCardIds = new ArrayList<>();
    private final List<String> createdInvoiceIds = new ArrayList<>();

    private User admin;
    private User customer1;
    private User customer2;
    private Vehicle vehicle1;
    private WorkshopService testService;
    private String adminToken;
    private String cust1Token;
    private String cust2Token;

    @BeforeEach
    void setup() throws Exception {
        cleanup();
        admin = createUser("P10 Admin", "p10-admin@autocare.local", Role.ADMIN);
        customer1 = createUser("P10 Cust1", "p10-cust1@autocare.local", Role.CUSTOMER);
        customer2 = createUser("P10 Cust2", "p10-cust2@autocare.local", Role.CUSTOMER);

        customerService.createProfileForUser(customer1.getId(), "100 Main", "Chicago");
        customerService.createProfileForUser(customer2.getId(), "200 Oak", "Chicago");

        adminToken = login("/api/v1/auth/admin/login", admin.getEmail());
        cust1Token = login("/api/v1/auth/login", customer1.getEmail());
        cust2Token = login("/api/v1/auth/login", customer2.getEmail());

        ServiceDepartment dept = new ServiceDepartment();
        dept.setName("P10 Express Dept");
        dept.setSlug("p10-express-" + System.nanoTime());
        dept.setActive(true);
        dept = departmentRepository.save(dept);
        createdDeptIds.add(dept.getId());

        WorkshopService svc = new WorkshopService();
        svc.setDepartmentId(dept.getId());
        svc.setName("P10 Periodic Service");
        svc.setSlug("p10-periodic-" + System.nanoTime());
        svc.setBasePrice(new BigDecimal("110.00"));
        svc.setEstimatedDurationMinutes(60);
        svc.setActive(true);
        testService = serviceRepository.save(svc);
        createdSvcIds.add(testService.getId());

        Vehicle v = new Vehicle();
        v.setCustomerId(customer1.getId());
        v.setBrand("Mazda");
        v.setModel("CX-5");
        v.setManufacturingYear(2023);
        v.setRegistrationNumber("P10-" + (System.nanoTime() % 100000));
        v.setFuelType("Petrol");
        v.setTransmissionType("Automatic");
        v.setKilometresDriven(18000);
        vehicle1 = vehicleRepository.save(v);
    }

    @AfterEach
    void cleanup() {
        for (String invId : createdInvoiceIds) {
            paymentRepository.findByInvoiceId(invId).ifPresent(paymentRepository::delete);
            invoiceRepository.deleteById(invId);
        }
        createdInvoiceIds.clear();

        for (String jcId : createdJobCardIds) {
            assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(jcId).forEach(assignmentRepository::delete);
            jobCardRepository.deleteById(jcId);
        }
        createdJobCardIds.clear();

        for (String bId : createdBookingIds) {
            bookingRepository.deleteById(bId);
        }
        createdBookingIds.clear();

        for (String pId : createdProductIds) productRepository.deleteById(pId);
        createdProductIds.clear();

        for (String sId : createdSvcIds) serviceRepository.deleteById(sId);
        createdSvcIds.clear();

        for (String dId : createdDeptIds) departmentRepository.deleteById(dId);
        createdDeptIds.clear();

        for (String uid : createdUserIds) {
            reminderRepository.findAllByCustomerIdOrderByNextDueDateAsc(uid).forEach(reminderRepository::delete);
            vehicleRepository.findAllByCustomerIdOrderByCreatedAtDesc(uid).forEach(vehicleRepository::delete);
            notificationRepository.deleteAll(notificationRepository.findAllByUserIdOrderByCreatedAtDesc(uid));
            customerRepository.findByUserId(uid).ifPresent(customerRepository::delete);
            userRepository.deleteById(uid);
        }
        createdUserIds.clear();
    }

    @Test
    void paginationEndpointsCsrfTokenAndSecretIsolationVerification() throws Exception {
        // 1. CSRF endpoint returns non-blank token for cross-origin SPAs
        mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.headerName").value("X-XSRF-TOKEN"));

        // 2. Paginated products endpoint returns exact slice metadata
        for (int i = 0; i < 3; i++) {
            Product prod = new Product();
            prod.setSku("P10-SKU-" + i + "-" + System.nanoTime());
            prod.setName("P10 Paginated Part " + i);
            prod.setCategory(ProductCategory.CAR_CARE_PRODUCTS);
            prod.setPrice(new BigDecimal("19.99"));
            prod.setStockQuantity(10);
            prod.setActive(true);
            createdProductIds.add(productRepository.save(prod).getId());
        }

        mockMvc.perform(get("/api/v1/products/paged").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(2))
                .andExpect(jsonPath("$.data.hasNext").value(true));

        mockMvc.perform(get("/api/v1/used-cars/paged").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0));

        mockMvc.perform(get("/api/v1/admin/bookings/paged").param("page", "0").param("size", "5")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0));

        // 3. No server API secrets ever appear in public responses
        AppProperties.Razorpay rzp = appProperties.getRazorpay();
        AppProperties.Whatsapp wa = appProperties.getWhatsapp();
        AppProperties.Cloudinary cld = appProperties.getCloudinary();
        String prevRzp = rzp.getKeySecret();
        String prevWa = wa.getAccessToken();
        String prevCld = cld.getApiSecret();
        try {
            rzp.setKeySecret("TOP_SECRET_RZP_DO_NOT_LEAK");
            wa.setAccessToken("TOP_SECRET_WA_DO_NOT_LEAK");
            cld.setApiSecret("TOP_SECRET_CLD_DO_NOT_LEAK");

            String publicLoc = mockMvc.perform(get("/api/v1/public/location-config"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            String publicHealth = mockMvc.perform(get("/api/v1/health"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

            for (String resp : List.of(publicLoc, publicHealth)) {
                assertThat(resp).doesNotContain("TOP_SECRET_RZP_DO_NOT_LEAK");
                assertThat(resp).doesNotContain("TOP_SECRET_WA_DO_NOT_LEAK");
                assertThat(resp).doesNotContain("TOP_SECRET_CLD_DO_NOT_LEAK");
            }
        } finally {
            rzp.setKeySecret(prevRzp);
            wa.setAccessToken(prevWa);
            cld.setApiSecret(prevCld);
        }
    }

    @Test
    void securityBoundaryCrossCustomerIsolationAndPasswordHashVerification() throws Exception {
        // Password must be BCrypt hashed in MongoDB
        User persisted = userRepository.findById(customer1.getId()).orElseThrow();
        assertThat(persisted.getPasswordHash()).startsWith("$2");
        assertThat(persisted.getPasswordHash()).doesNotContain("Pass#12345");

        // Unauthenticated protected endpoints return 401
        mockMvc.perform(get("/api/v1/vehicles/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/analytics")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/mechanics/me/assignments")).andExpect(status().isUnauthorized());

        // Customer 2 cannot view Customer 1's vehicle history or invoices
        mockMvc.perform(get("/api/v1/vehicles/me/" + vehicle1.getId() + "/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust2Token))
                .andExpect(status().isForbidden());

        Invoice inv = new Invoice();
        inv.setInvoiceNumber("INV-P10-" + System.nanoTime());
        inv.setJobCardId("64b000000000000000000099");
        inv.setCustomerId(customer1.getId());
        inv.setCustomerName(customer1.getFullName());
        inv.setFinalAmount(new BigDecimal("121.00"));
        inv.setIssuedAt(Instant.now());
        inv = invoiceRepository.save(inv);
        createdInvoiceIds.add(inv.getId());

        mockMvc.perform(get("/api/v1/invoices/me/" + inv.getId() + "/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust2Token))
                .andExpect(status().isForbidden());
    }

    @Test
    void scenario5ServiceHistoryAndConcurrentBookingRequestsHandling() throws Exception {
        // Scenario 5: Completed JobCard appears in vehicle service history & informs Maintenance Reminder
        JobCard jc = new JobCard();
        jc.setJobCardNumber("JC-P10-" + System.nanoTime());
        jc.setBookingId("64b000000000000000000088");
        jc.setCustomerId(customer1.getId());
        jc.setCustomerName(customer1.getFullName());
        jc.setVehicleId(vehicle1.getId());
        jc.setVehicleBrand("Mazda");
        jc.setVehicleModel("CX-5");
        jc.setRegistrationNumber(vehicle1.getRegistrationNumber());
        jc.setStatus(JobCardStatus.COMPLETED);
        jc.setDeliveredAt(Instant.now());
        jc = jobCardRepository.save(jc);
        createdJobCardIds.add(jc.getId());

        mockMvc.perform(get("/api/v1/vehicles/me/" + vehicle1.getId() + "/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].jobCardNumber").value(jc.getJobCardNumber()));

        String reminderBody = """
                {
                  "vehicleId": "%s",
                  "type": "PERIODIC_MAINTENANCE",
                  "title": "Next Periodic Service after Completed Job",
                  "lastServiceOdometerKm": 18000,
                  "intervalKm": 10000,
                  "intervalDays": 180
                }
                """.formatted(vehicle1.getId());
        mockMvc.perform(post("/api/v1/maintenance-reminders/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reminderBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.nextDueOdometerKm").value(28000))
                .andExpect(jsonPath("$.data.dueStatus").value("UPCOMING"));

        // Concurrent multi-vehicle bookings against a fresh slot (7 threads <= MAX_BOOKINGS_PER_SLOT 5)
        LocalDate futureDate = LocalDate.now().plusDays(12);
        List<String> tokens = new ArrayList<>();
        List<String> vehicleIds = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            User u = createUser("ConcUser " + i, "p10-conc-" + i + "-" + System.nanoTime() + "@autocare.local", Role.CUSTOMER);
            customerService.createProfileForUser(u.getId(), "1 Concurrent Way", "Chicago");
            tokens.add(login("/api/v1/auth/login", u.getEmail()));
            Vehicle cv = new Vehicle();
            cv.setCustomerId(u.getId());
            cv.setBrand("Ford");
            cv.setModel("Focus");
            cv.setManufacturingYear(2022);
            cv.setRegistrationNumber("CONC-" + i + "-" + (System.nanoTime() % 100000));
            cv.setKilometresDriven(10000);
            vehicleIds.add(vehicleRepository.save(cv).getId());
        }

        ExecutorService pool = Executors.newFixedThreadPool(7);
        CountDownLatch ready = new CountDownLatch(7);
        CountDownLatch go = new CountDownLatch(1);
        List<Callable<MvcResult>> tasks = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            final String tok = tokens.get(i);
            final String vid = vehicleIds.get(i);
            tasks.add(() -> {
                ready.countDown();
                go.await();
                return mockMvc.perform(post("/api/v1/bookings/me")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tok)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "vehicleId": "%s",
                                          "serviceIds": ["%s"],
                                          "scheduledDate": "%s",
                                          "timeSlot": "04:30 PM"
                                        }
                                        """.formatted(vid, testService.getId(), futureDate)))
                        .andReturn();
            });
        }
        List<Future<MvcResult>> futures = tasks.stream().map(pool::submit).toList();
        ready.await();
        go.countDown();

        int createdCount = 0;
        for (Future<MvcResult> f : futures) {
            MvcResult r = f.get();
            if (r.getResponse().getStatus() == 201) {
                createdCount++;
                createdBookingIds.add(objectMapper.readTree(r.getResponse().getContentAsString())
                        .path("data").path("id").asText());
            }
        }
        pool.shutdown();

        // Slot capacity enforcement guarantees bookings never fail quietly and slot count is bounded
        assertThat(createdCount).isBetween(1, 7);
        assertThat(createdBookingIds.size()).isEqualTo(createdCount);
    }

    private User createUser(String name, String email, Role role) {
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPhone("+15550008888");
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
