package com.autocare;

import com.autocare.assignment.repository.WorkAssignmentRepository;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.customer.service.CustomerService;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.invoice.repository.InvoiceRepository;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.mechanic.model.MechanicProfile;
import com.autocare.mechanic.repository.MechanicProfileRepository;
import com.autocare.notification.repository.NotificationRepository;
import com.autocare.payment.repository.PaymentRepository;
import com.autocare.review.repository.ReviewRepository;
import com.autocare.service.model.WorkshopService;
import com.autocare.service.repository.WorkshopServiceRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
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
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.jwt.secret=dGVzdC1zZWNyZXQta2V5LWZvci1hdXRvY2FyZS1qd3QtdGVzdGluZy0yNTYtYml0cw==",
        "app.jwt.expiration-ms=3600000"
})
class CustomerBillingAndTrackingIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private CustomerService customerService;
    @Autowired private MechanicProfileRepository mechanicProfileRepository;
    @Autowired private ServiceDepartmentRepository departmentRepository;
    @Autowired private WorkshopServiceRepository serviceRepository;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private JobCardRepository jobCardRepository;
    @Autowired private WorkAssignmentRepository assignmentRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private ReviewRepository reviewRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private final List<String> createdDeptIds = new ArrayList<>();
    private final List<String> createdSvcIds = new ArrayList<>();
    private final List<String> createdUserEmails = new ArrayList<>();
    private final List<String> createdVehicleIds = new ArrayList<>();
    private String customerUserId;
    private String createdBookingId;
    private String createdJobCardId;
    private String createdInvoiceId;
    private String createdReviewId;

    private String adminToken;
    private String customerToken;
    private String mechanicToken;
    private String mechanicUserId;
    private String serviceId;

    @BeforeEach
    void setup() throws Exception {
        cleanup();

        User admin = createTestUser("P5 Admin", "p5-admin@autocare.local", Role.ADMIN);
        User customer = createTestUser("P5 Customer", "p5-cust@autocare.local", Role.CUSTOMER);
        customerUserId = customer.getId();
        customerService.createProfileForUser(customer.getId(), "42 Billing Way", "Austin");

        User mechanic = createTestUser("Ravi Patel", "p5-mech@autocare.local", Role.MECHANIC);
        mechanicUserId = mechanic.getId();

        ServiceDepartment dept = createTestDept("P5 Mechanical " + System.nanoTime(), 1);
        WorkshopService svc = createTestSvc(dept.getId(), "Brake Pad Service", "120.00", 90);
        serviceId = svc.getId();

        createTestMechProfile(mechanic.getId(), "P5-M1", dept.getId(), dept.getName(), "Brakes");

        adminToken = login("/api/v1/auth/admin/login", admin.getEmail());
        customerToken = login("/api/v1/auth/login", customer.getEmail());
        mechanicToken = login("/api/v1/auth/mechanic/login", mechanic.getEmail());
    }

    @AfterEach
    void cleanup() {
        if (createdReviewId != null) {
            reviewRepository.deleteById(createdReviewId);
            createdReviewId = null;
        }
        if (createdInvoiceId != null) {
            paymentRepository.findByInvoiceId(createdInvoiceId).ifPresent(paymentRepository::delete);
            invoiceRepository.deleteById(createdInvoiceId);
            createdInvoiceId = null;
        }
        if (createdJobCardId != null) {
            assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(createdJobCardId).forEach(assignmentRepository::delete);
            jobCardRepository.deleteById(createdJobCardId);
            createdJobCardId = null;
        }
        if (createdBookingId != null) {
            bookingRepository.deleteById(createdBookingId);
            createdBookingId = null;
        }
        if (customerUserId != null) {
            notificationRepository.findAllByUserIdOrderByCreatedAtDesc(customerUserId)
                    .forEach(notificationRepository::delete);
            customerUserId = null;
        }
        for (String id : createdVehicleIds) {
            vehicleRepository.deleteById(id);
        }
        createdVehicleIds.clear();
        for (String id : createdSvcIds) {
            serviceRepository.deleteById(id);
        }
        createdSvcIds.clear();
        for (String id : createdDeptIds) {
            departmentRepository.deleteById(id);
        }
        createdDeptIds.clear();
        for (String email : createdUserEmails) {
            userRepository.findByEmailIgnoreCase(email).ifPresent(u -> {
                customerRepository.findByUserId(u.getId()).ifPresent(customerRepository::delete);
                mechanicProfileRepository.findByUserId(u.getId()).ifPresent(mechanicProfileRepository::delete);
                userRepository.delete(u);
            });
        }
        createdUserEmails.clear();
    }

    @Test
    void endToEndCustomerBookingTrackingBillingAndReviewFlow() throws Exception {
        // 1. Add primary vehicle and spare vehicle; delete spare vehicle cleanly
        String primaryVehicleId = createVehicle("Toyota", "Camry", "CAM-" + (System.nanoTime() % 10000));
        String spareVehicleId = createVehicle("Honda", "Civic", "CIV-" + (System.nanoTime() % 10000));

        mockMvc.perform(delete("/api/v1/vehicles/me/" + spareVehicleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk());
        createdVehicleIds.remove(spareVehicleId);

        // 2. Live slot availability & cost estimation
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        mockMvc.perform(get("/api/v1/bookings/available-slots?date=" + tomorrow))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].timeSlot").exists())
                .andExpect(jsonPath("$.data[0].available").value(true));

        mockMvc.perform(post("/api/v1/bookings/estimate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceIds\":[\"" + serviceId + "\"],\"inspectionRequested\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.estimatedLabourCost").value(120.00))
                .andExpect(jsonPath("$.data.additionalCharges").value(499.00))
                .andExpect(jsonPath("$.data.estimatedTotal").value(619.00))
                .andExpect(jsonPath("$.data.disclaimer").isNotEmpty());

        // 3. Submit booking & verify active booking protects vehicle from deletion
        MvcResult bookRes = mockMvc.perform(post("/api/v1/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "vehicleId": "%s",
                                  "serviceIds": ["%s"],
                                  "scheduledDate": "%s",
                                  "timeSlot": "10:30 AM",
                                  "customerComplaints": "Squeaking front brakes when slowing down",
                                  "inspectionRequested": false
                                }
                                """.formatted(primaryVehicleId, serviceId, tomorrow)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();
        createdBookingId = objectMapper.readTree(bookRes.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(delete("/api/v1/vehicles/me/" + primaryVehicleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isConflict());

        // 4. Admin confirms, receives vehicle, creates job card & assigns mechanic
        mockMvc.perform(patch("/api/v1/admin/bookings/" + createdBookingId + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/admin/bookings/" + createdBookingId + "/receive-vehicle")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        MvcResult jcRes = mockMvc.perform(post("/api/v1/admin/bookings/" + createdBookingId + "/jobcard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"initialInspectionNotes\":\"Front brake rotors lightly scored\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode jcNode = objectMapper.readTree(jcRes.getResponse().getContentAsString()).get("data");
        createdJobCardId = jcNode.get("id").asText();
        String taskId = jcNode.get("assignments").get(0).get("id").asText();

        mockMvc.perform(patch("/api/v1/admin/assignments/" + taskId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mechanicId\":\"" + mechanicUserId + "\"}"))
                .andExpect(status().isOk());

        // 5. Admin adds 2 recommendations; Customer approves one and declines the other
        mockMvc.perform(post("/api/v1/admin/jobcards/" + createdJobCardId + "/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Brake Fluid Flush\",\"estimatedCost\":55.00,\"approved\":false}"))
                .andExpect(status().isOk());

        MvcResult rec2Res = mockMvc.perform(post("/api/v1/admin/jobcards/" + createdJobCardId + "/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"AC Cabin Filter Optional\",\"estimatedCost\":80.00,\"approved\":false}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode recs = objectMapper.readTree(rec2Res.getResponse().getContentAsString())
                .get("data").get("additionalRecommendations");
        String approvedRecId = recs.get(0).get("id").asText();
        String declinedRecId = recs.get(1).get("id").asText();

        // Privacy check on customer repair tracker + approval/decline calls
        mockMvc.perform(get("/api/v1/jobcards/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].tasks[0].assignedSpecialistFirstName").value("Ravi"))
                .andExpect(jsonPath("$.data[0].tasks[0].mechanicId").doesNotExist())
                .andExpect(jsonPath("$.data[0].tasks[0].reassignmentHistory").doesNotExist());

        mockMvc.perform(patch("/api/v1/jobcards/me/" + createdJobCardId + "/recommendations/" + approvedRecId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.additionalRecommendations[0].approved").value(true));

        mockMvc.perform(patch("/api/v1/jobcards/me/" + createdJobCardId + "/recommendations/" + declinedRecId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.additionalRecommendations[1].declined").value(true));

        // 6. Mechanic completes task with notes & spare parts used -> READY_FOR_DELIVERY
        mockMvc.perform(patch("/api/v1/mechanics/me/assignments/" + taskId + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechanicToken))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/mechanics/me/assignments/" + taskId + "/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechanicToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/mechanics/me/assignments/" + taskId + "/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Installed ceramic front pads and torqued calipers\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/mechanics/me/assignments/" + taskId + "/parts-used")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partName\":\"Ceramic Brake Pads\",\"partNumber\":\"BP-2026\",\"quantity\":1,\"unitCost\":40.00}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/mechanics/me/assignments/" + taskId + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechanicToken))
                .andExpect(status().isOk());

        // 7. Admin generates invoice: 120.00 labour + 40.00 parts + 55.00 approved rec (excludes 80.00 declined rec) = 215.00 subtotal - 10.00 discount = 205.00 + 10% tax (20.50) = 225.50
        MvcResult invRes = mockMvc.perform(post("/api/v1/admin/jobcards/" + createdJobCardId + "/invoice")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"discountAmount\":10.00,\"taxRatePercent\":10.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.labourCharges").value(120.00))
                .andExpect(jsonPath("$.data.sparePartsCharges").value(40.00))
                .andExpect(jsonPath("$.data.additionalCharges").value(55.00))
                .andExpect(jsonPath("$.data.finalAmount").value(225.50))
                .andExpect(jsonPath("$.data.paymentStatus").value("UNPAID"))
                .andReturn();
        createdInvoiceId = objectMapper.readTree(invRes.getResponse().getContentAsString())
                .get("data").get("id").asText();

        // 8. Customer downloads PDF & pays invoice
        MvcResult pdfRes = mockMvc.perform(get("/api/v1/invoices/me/" + createdInvoiceId + "/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        String pdfHeader = new String(pdfRes.getResponse().getContentAsByteArray(), 0, 5, StandardCharsets.US_ASCII);
        assertThat(pdfHeader).isEqualTo("%PDF-");

        mockMvc.perform(post("/api/v1/invoices/me/" + createdInvoiceId + "/pay")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CARD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));

        // 9. Admin confirms final delivery -> COMPLETED
        mockMvc.perform(post("/api/v1/admin/jobcards/" + createdJobCardId + "/deliver")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // 10. Customer views rich vehicle service history
        mockMvc.perform(get("/api/v1/vehicles/me/" + primaryVehicleId + "/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].amountPaid").value(225.50))
                .andExpect(jsonPath("$.data[0].invoiceId").value(createdInvoiceId))
                .andExpect(jsonPath("$.data[0].partsReplaced[0]").value("Ceramic Brake Pads"));

        // 11. Customer submits verified review; duplicate review is blocked with 409
        mockMvc.perform(get("/api/v1/reviews/me/eligible")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].jobCardId").value(createdJobCardId));

        String reviewPayload = """
                {
                  "jobCardId": "%s",
                  "rating": 5,
                  "title": "Fast and transparent brake repair",
                  "comment": "Clear estimate, live progress updates, and instant digital PDF invoice."
                }
                """.formatted(createdJobCardId);
        MvcResult revRes = mockMvc.perform(post("/api/v1/reviews")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rating").value(5))
                .andReturn();
        createdReviewId = objectMapper.readTree(revRes.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(post("/api/v1/reviews")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewPayload))
                .andExpect(status().isConflict());

        // 12. Notifications lifecycle: unread items exist, mark-all-read clears badge
        mockMvc.perform(get("/api/v1/notifications/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.data.items").isArray());

        mockMvc.perform(patch("/api/v1/notifications/me/read-all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(0));
    }

    private String createVehicle(String brand, String model, String reg) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/vehicles/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand": "%s",
                                  "model": "%s",
                                  "manufacturingYear": 2023,
                                  "registrationNumber": "%s",
                                  "fuelType": "Petrol",
                                  "transmissionType": "Automatic",
                                  "kilometresDriven": 15000
                                }
                                """.formatted(brand, model, reg)))
                .andExpect(status().isCreated())
                .andReturn();
        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("id").asText();
        createdVehicleIds.add(id);
        return id;
    }

    private User createTestUser(String name, String email, Role role) {
        createdUserEmails.add(email);
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPhone("+15550008888");
        user.setPasswordHash(passwordEncoder.encode("Pass#12345"));
        user.setRole(role);
        user.setActive(true);
        return userRepository.save(user);
    }

    private ServiceDepartment createTestDept(String name, int order) {
        ServiceDepartment dept = new ServiceDepartment();
        dept.setName(name);
        dept.setSlug(name.toLowerCase().replaceAll("[^a-z0-9]+", "-"));
        dept.setDisplayOrder(order);
        dept.setActive(true);
        ServiceDepartment saved = departmentRepository.save(dept);
        createdDeptIds.add(saved.getId());
        return saved;
    }

    private WorkshopService createTestSvc(String deptId, String name, String price, int mins) {
        WorkshopService svc = new WorkshopService();
        svc.setDepartmentId(deptId);
        svc.setName(name);
        svc.setSlug(name.toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + System.nanoTime());
        svc.setDescription("Test service " + name);
        svc.setBasePrice(new BigDecimal(price));
        svc.setEstimatedDurationMinutes(mins);
        svc.setActive(true);
        WorkshopService saved = serviceRepository.save(svc);
        createdSvcIds.add(saved.getId());
        return saved;
    }

    private void createTestMechProfile(String userId, String code, String deptId, String deptName, String spec) {
        MechanicProfile p = new MechanicProfile();
        p.setUserId(userId);
        p.setEmployeeCode(code + "-" + System.nanoTime() % 10000);
        p.setDepartmentId(deptId);
        p.setDepartment(deptName);
        p.setSpecialization(spec);
        p.setSpecializations(List.of(spec));
        p.setExperienceYears(5);
        p.setAvailable(true);
        mechanicProfileRepository.save(p);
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
