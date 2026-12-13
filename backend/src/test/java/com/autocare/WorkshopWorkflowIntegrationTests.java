package com.autocare;

import com.autocare.assignment.repository.WorkAssignmentRepository;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.customer.service.CustomerService;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.mechanic.model.MechanicProfile;
import com.autocare.mechanic.repository.MechanicProfileRepository;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.jwt.secret=dGVzdC1zZWNyZXQta2V5LWZvci1hdXRvY2FyZS1qd3QtdGVzdGluZy0yNTYtYml0cw==",
        "app.jwt.expiration-ms=3600000"
})
class WorkshopWorkflowIntegrationTests {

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
    @Autowired private PasswordEncoder passwordEncoder;

    private final List<String> createdDeptIds = new ArrayList<>();
    private final List<String> createdSvcIds = new ArrayList<>();
    private final List<String> createdUserEmails = new ArrayList<>();
    private String createdVehicleId;
    private String createdBookingId;
    private String createdJobCardId;

    private String adminToken;
    private String customerToken;
    private String mechAToken;
    private String mechBToken;
    private String mechCToken;
    private String mechAUserId;
    private String mechBUserId;
    private String mechCUserId;
    private String svc1Id;
    private String svc2Id;
    private String svc3Id;

    @BeforeEach
    void setup() throws Exception {
        cleanup();

        User admin = createTestUser("WF Admin", "wf-admin@autocare.local", Role.ADMIN);
        User customer = createTestUser("WF Customer", "wf-cust@autocare.local", Role.CUSTOMER);
        customerService.createProfileForUser(customer.getId(), "10 Test Rd", "Springfield");

        User mechA = createTestUser("Mech A", "wf-mecha@autocare.local", Role.MECHANIC);
        User mechB = createTestUser("Mech B", "wf-mechb@autocare.local", Role.MECHANIC);
        User mechC = createTestUser("Mech C", "wf-mechc@autocare.local", Role.MECHANIC);
        mechAUserId = mechA.getId();
        mechBUserId = mechB.getId();
        mechCUserId = mechC.getId();

        ServiceDepartment dept1 = createTestDept("WF Mechanical " + System.nanoTime(), 1);
        ServiceDepartment dept2 = createTestDept("WF Detailing " + System.nanoTime(), 2);
        ServiceDepartment dept3 = createTestDept("WF Alignment " + System.nanoTime(), 3);

        WorkshopService s1 = createTestSvc(dept1.getId(), "Engine oil change", "90.00", 60);
        WorkshopService s2 = createTestSvc(dept2.getId(), "Car washing", "45.00", 45);
        WorkshopService s3 = createTestSvc(dept3.getId(), "Wheel alignment", "80.00", 60);
        svc1Id = s1.getId();
        svc2Id = s2.getId();
        svc3Id = s3.getId();

        createTestMechProfile(mechA.getId(), "WF-M1", dept1.getId(), dept1.getName(), "Engine");
        createTestMechProfile(mechB.getId(), "WF-M2", dept2.getId(), dept2.getName(), "Detailing");
        createTestMechProfile(mechC.getId(), "WF-M3", dept3.getId(), dept3.getName(), "Alignment");

        adminToken = login("/api/v1/auth/admin/login", admin.getEmail());
        customerToken = login("/api/v1/auth/login", customer.getEmail());
        mechAToken = login("/api/v1/auth/mechanic/login", mechA.getEmail());
        mechBToken = login("/api/v1/auth/mechanic/login", mechB.getEmail());
        mechCToken = login("/api/v1/auth/mechanic/login", mechC.getEmail());
    }

    @AfterEach
    void cleanup() {
        if (createdJobCardId != null) {
            assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(createdJobCardId).forEach(assignmentRepository::delete);
            jobCardRepository.deleteById(createdJobCardId);
            createdJobCardId = null;
        }
        if (createdBookingId != null) {
            bookingRepository.deleteById(createdBookingId);
            createdBookingId = null;
        }
        if (createdVehicleId != null) {
            vehicleRepository.deleteById(createdVehicleId);
            createdVehicleId = null;
        }
        for (String id : createdSvcIds) serviceRepository.deleteById(id);
        createdSvcIds.clear();
        for (String id : createdDeptIds) departmentRepository.deleteById(id);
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
    void completeMultiServiceMultiMechanicWorkshopWorkflow() throws Exception {
        // 1. Customer adds Hyundai i20
        String regNumber = "I20-" + (System.nanoTime() % 100000);
        String vehicleBody = """
                {
                  "brand": "Hyundai",
                  "model": "i20",
                  "manufacturingYear": 2022,
                  "registrationNumber": "%s",
                  "fuelType": "Petrol",
                  "transmissionType": "Manual",
                  "kilometresDriven": 24500
                }
                """.formatted(regNumber);

        MvcResult vehRes = mockMvc.perform(post("/api/v1/vehicles/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.brand").value("Hyundai"))
                .andReturn();
        createdVehicleId = objectMapper.readTree(vehRes.getResponse().getContentAsString())
                .get("data").get("id").asText();

        LocalDate tomorrow = LocalDate.now().plusDays(1);

        // 2. Past date booking must be rejected
        String pastBooking = """
                {
                  "vehicleId": "%s",
                  "serviceIds": ["%s"],
                  "scheduledDate": "%s",
                  "timeSlot": "09:00 AM"
                }
                """.formatted(createdVehicleId, svc1Id, LocalDate.now().minusDays(1));
        mockMvc.perform(post("/api/v1/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pastBooking))
                .andExpect(status().isBadRequest());

        // 3. Customer books 3 services in one appointment
        String bookingBody = """
                {
                  "vehicleId": "%s",
                  "serviceIds": ["%s", "%s", "%s"],
                  "scheduledDate": "%s",
                  "timeSlot": "09:00 AM",
                  "customerComplaints": "Slight vibration at highway speed and due for oil change",
                  "inspectionRequested": true
                }
                """.formatted(createdVehicleId, svc1Id, svc2Id, svc3Id, tomorrow);

        MvcResult bookRes = mockMvc.perform(post("/api/v1/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.services.length()").value(3))
                .andReturn();
        createdBookingId = objectMapper.readTree(bookRes.getResponse().getContentAsString())
                .get("data").get("id").asText();

        // Duplicate booking on same vehicle/date/slot must fail with 409
        mockMvc.perform(post("/api/v1/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody))
                .andExpect(status().isConflict());

        // 4. Admin confirms booking -> receives vehicle -> creates Job Card
        mockMvc.perform(patch("/api/v1/admin/bookings/" + createdBookingId + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));

        mockMvc.perform(patch("/api/v1/admin/bookings/" + createdBookingId + "/receive-vehicle")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VEHICLE_RECEIVED"));

        MvcResult jcRes = mockMvc.perform(post("/api/v1/admin/bookings/" + createdBookingId + "/jobcard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"initialInspectionNotes\":\"Front tyres show minor outer wear\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.assignments.length()").value(3))
                .andReturn();

        JsonNode jcData = objectMapper.readTree(jcRes.getResponse().getContentAsString()).get("data");
        createdJobCardId = jcData.get("id").asText();

        String task1Id = findTaskId(jcData.get("assignments"), "Engine oil change");
        String task2Id = findTaskId(jcData.get("assignments"), "Car washing");
        String task3Id = findTaskId(jcData.get("assignments"), "Wheel alignment");

        // 5. Admin manually assigns Task 1 -> Mech A, Task 2 -> Mech B, Task 3 -> Mech C
        assignTask(task1Id, mechAUserId);
        assignTask(task2Id, mechBUserId);
        assignTask(task3Id, mechAUserId);

        // Reassign Task 3 -> Mech C with audit record
        mockMvc.perform(patch("/api/v1/admin/assignments/" + task3Id + "/reassign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mechanicId\":\"" + mechCUserId + "\",\"reason\":\"Specialist alignment bay load\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mechanicId").value(mechCUserId))
                .andExpect(jsonPath("$.data.reassignmentHistory.length()").value(1));

        // 6. Mechanic A can see ONLY Task 1, and cannot access Task 2 (403)
        mockMvc.perform(get("/api/v1/mechanics/me/assignments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(task1Id));

        mockMvc.perform(patch("/api/v1/mechanics/me/assignments/" + task2Id + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechAToken))
                .andExpect(status().isForbidden());

        // 7. Mechanic A executes Task 1 (accept -> start -> note -> part -> photo -> complete)
        executeMechanicTask(task1Id, mechAToken, "Replaced 4.2L 5W-30 synthetic oil", "Oil Filter", "AC-OF-1", "45.00");

        // JobCard must still be IN_PROGRESS (2 tasks remaining)
        mockMvc.perform(get("/api/v1/admin/jobcards/" + createdJobCardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        // Delivery before all tasks complete must fail
        mockMvc.perform(post("/api/v1/admin/jobcards/" + createdJobCardId + "/deliver")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // 8. Mechanic B completes Task 2 and Mechanic C completes Task 3 -> READY_FOR_DELIVERY
        executeMechanicTask(task2Id, mechBToken, "Exterior foam wash and vacuum completed", null, null, null);
        executeMechanicTask(task3Id, mechCToken, "Toe and camber calibrated to OEM spec", null, null, null);

        mockMvc.perform(get("/api/v1/admin/jobcards/" + createdJobCardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("READY_FOR_DELIVERY"));

        // Non-admin cannot confirm delivery
        mockMvc.perform(post("/api/v1/admin/jobcards/" + createdJobCardId + "/deliver")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechAToken))
                .andExpect(status().isForbidden());

        // 9. Admin confirms final vehicle delivery -> JobCard & Booking become COMPLETED
        mockMvc.perform(post("/api/v1/admin/jobcards/" + createdJobCardId + "/deliver")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        mockMvc.perform(get("/api/v1/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("COMPLETED"));

        assertThat(jobCardRepository.findById(createdJobCardId)).isPresent();
    }

    private void assignTask(String taskId, String mechanicId) throws Exception {
        mockMvc.perform(patch("/api/v1/admin/assignments/" + taskId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mechanicId\":\"" + mechanicId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"));
    }

    private void executeMechanicTask(
            String taskId,
            String token,
            String note,
            String partName,
            String partNum,
            String unitCost
    ) throws Exception {
        mockMvc.perform(patch("/api/v1/mechanics/me/assignments/" + taskId + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"));

        mockMvc.perform(patch("/api/v1/mechanics/me/assignments/" + taskId + "/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/v1/mechanics/me/assignments/" + taskId + "/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"" + note + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/mechanics/me/assignments/" + taskId + "/photos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"photoType\":\"BEFORE\",\"url\":\"/uploads/workshop/before-test.jpg\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/mechanics/me/assignments/" + taskId + "/photos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"photoType\":\"AFTER\",\"url\":\"/uploads/workshop/after-test.jpg\"}"))
                .andExpect(status().isOk());

        if (partName != null) {
            mockMvc.perform(post("/api/v1/mechanics/me/assignments/" + taskId + "/parts-used")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"partName\":\"" + partName + "\",\"partNumber\":\"" + partNum + "\",\"quantity\":1,\"unitCost\":" + unitCost + "}"))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(patch("/api/v1/mechanics/me/assignments/" + taskId + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    private String findTaskId(JsonNode assignments, String title) {
        for (JsonNode node : assignments) {
            if (title.equals(node.get("taskTitle").asText())) {
                return node.get("id").asText();
            }
        }
        throw new AssertionError("Missing task: " + title);
    }

    private User createTestUser(String name, String email, Role role) {
        createdUserEmails.add(email);
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPhone("+15550009999");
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
        p.setExperienceYears(4);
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
