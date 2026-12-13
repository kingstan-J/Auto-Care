package com.autocare;

import com.autocare.auth.repository.RevokedTokenRepository;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.mechanic.repository.MechanicProfileRepository;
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
class AuthAndSecurityIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private MechanicProfileRepository mechanicProfileRepository;

    @Autowired
    private RevokedTokenRepository revokedTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String TEST_ADMIN_EMAIL = "test-admin@autocare.local";
    private static final String TEST_CUSTOMER_EMAIL = "test-cust@autocare.local";
    private static final String TEST_MECHANIC_EMAIL = "test-mech@autocare.local";

    @BeforeEach
    void setupAdmin() {
        cleanupTestUsers();
        User admin = new User();
        admin.setFullName("Test Admin");
        admin.setEmail(TEST_ADMIN_EMAIL);
        admin.setPhone("+15550001111");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass#123"));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);
    }

    @AfterEach
    void cleanupTestUsers() {
        for (String email : new String[]{TEST_ADMIN_EMAIL, TEST_CUSTOMER_EMAIL, TEST_MECHANIC_EMAIL}) {
            userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
                customerRepository.findByUserId(user.getId()).ifPresent(customerRepository::delete);
                mechanicProfileRepository.findByUserId(user.getId()).ifPresent(mechanicProfileRepository::delete);
                userRepository.delete(user);
            });
        }
        revokedTokenRepository.deleteAll();
    }

    @Test
    void customerRegistrationLoginLogoutAndRoleEnforcement() throws Exception {
        // 1. Register customer
        String registerBody = """
                {
                  "fullName": "Test Customer",
                  "email": "%s",
                  "phone": "+15550002222",
                  "password": "CustPass#123",
                  "address": "10 Main St",
                  "city": "Springfield"
                }
                """.formatted(TEST_CUSTOMER_EMAIL);

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.role").value("CUSTOMER"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String customerToken = regJson.get("data").get("token").asText();
        assertThat(customerToken).isNotBlank();

        // Password must be BCrypt hashed
        User savedCustomer = userRepository.findByEmailIgnoreCase(TEST_CUSTOMER_EMAIL).orElseThrow();
        assertThat(savedCustomer.getPasswordHash()).isNotEqualTo("CustPass#123");
        assertThat(customerRepository.findByUserId(savedCustomer.getId())).isPresent();

        // 2. Customer can access customer dashboard but NOT admin or mechanic endpoints
        mockMvc.perform(get("/api/v1/customers/me/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/mechanics/me/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // 3. Logout invalidates token
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanCreateAndDeactivateMechanicAndDeactivationRevokesToken() throws Exception {
        // 1. Admin login via admin portal endpoint
        String adminLogin = """
                {"email": "%s", "password": "AdminPass#123"}
                """.formatted(TEST_ADMIN_EMAIL);

        MvcResult adminRes = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLogin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"))
                .andReturn();

        String adminToken = objectMapper.readTree(adminRes.getResponse().getContentAsString())
                .get("data").get("token").asText();

        // 2. Admin creates mechanic
        String createMechBody = """
                {
                  "fullName": "Test Mechanic",
                  "email": "%s",
                  "phone": "+15550003333",
                  "password": "MechPass#123",
                  "specialization": "Wheel Alignment",
                  "department": "Wheel and Tyre Alignment",
                  "experienceYears": 5,
                  "certifications": ["ASE Alignment"],
                  "bio": "Alignment specialist",
                  "available": true
                }
                """.formatted(TEST_MECHANIC_EMAIL);

        MvcResult createMechRes = mockMvc.perform(post("/api/v1/admin/mechanics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createMechBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.specialization").value("Wheel Alignment"))
                .andReturn();

        String mechUserId = objectMapper.readTree(createMechRes.getResponse().getContentAsString())
                .get("data").get("userId").asText();

        // 3. Mechanic logs in via mechanic portal endpoint
        String mechLogin = """
                {"email": "%s", "password": "MechPass#123"}
                """.formatted(TEST_MECHANIC_EMAIL);

        MvcResult mechLoginRes = mockMvc.perform(post("/api/v1/auth/mechanic/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mechLogin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.role").value("MECHANIC"))
                .andReturn();

        String mechToken = objectMapper.readTree(mechLoginRes.getResponse().getContentAsString())
                .get("data").get("token").asText();

        // Mechanic cannot use admin login endpoint or access admin APIs
        mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mechLogin))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/mechanics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechToken))
                .andExpect(status().isForbidden());

        // 4. Admin deactivates mechanic -> existing mechanic JWT immediately rejected
        mockMvc.perform(patch("/api/v1/admin/mechanics/" + mechUserId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(get("/api/v1/mechanics/me/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mechToken))
                .andExpect(status().isUnauthorized());
    }
}
