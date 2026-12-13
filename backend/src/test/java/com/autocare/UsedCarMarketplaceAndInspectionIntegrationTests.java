package com.autocare;

import com.autocare.customer.repository.CustomerRepository;
import com.autocare.customer.service.CustomerService;
import com.autocare.inspection.repository.VehicleInspectionRepository;
import com.autocare.notification.repository.NotificationRepository;
import com.autocare.usedcar.repository.ListingEnquiryRepository;
import com.autocare.usedcar.repository.UsedCarListingRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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
class UsedCarMarketplaceAndInspectionIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private CustomerService customerService;
    @Autowired private UsedCarListingRepository listingRepository;
    @Autowired private ListingEnquiryRepository enquiryRepository;
    @Autowired private VehicleInspectionRepository inspectionRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private final List<String> createdUserEmails = new ArrayList<>();
    private final List<String> createdUserIds = new ArrayList<>();
    private String createdListingId;
    private String createdInspectionId;

    private String adminToken;
    private String sellerToken;
    private String buyerToken;
    private String mech1Token;
    private String mech2Token;
    private String mech1Id;

    @BeforeEach
    void setup() throws Exception {
        cleanup();
        User admin = createTestUser("P7 Admin", "p7-admin@autocare.local", Role.ADMIN);
        User seller = createTestUser("Clara Seller", "p7-seller@autocare.local", Role.CUSTOMER);
        User buyer = createTestUser("Sam Buyer", "p7-buyer@autocare.local", Role.CUSTOMER);
        User mech1 = createTestUser("Liam Mech", "p7-mech1@autocare.local", Role.MECHANIC);
        User mech2 = createTestUser("Other Mech", "p7-mech2@autocare.local", Role.MECHANIC);

        customerService.createProfileForUser(seller.getId(), "12 Seller Ave", "Portland");
        customerService.createProfileForUser(buyer.getId(), "44 Buyer Ln", "Seattle");
        mech1Id = mech1.getId();

        adminToken = login("/api/v1/auth/admin/login", admin.getEmail());
        sellerToken = login("/api/v1/auth/login", seller.getEmail());
        buyerToken = login("/api/v1/auth/login", buyer.getEmail());
        mech1Token = login("/api/v1/auth/mechanic/login", mech1.getEmail());
        mech2Token = login("/api/v1/auth/mechanic/login", mech2.getEmail());
    }

    @AfterEach
    void cleanup() {
        if (createdInspectionId != null) {
            inspectionRepository.deleteById(createdInspectionId);
            createdInspectionId = null;
        }
        if (createdListingId != null) {
            enquiryRepository.findAllByListingIdOrderByCreatedAtDesc(createdListingId)
                    .forEach(enquiryRepository::delete);
            listingRepository.deleteById(createdListingId);
            createdListingId = null;
        }
        for (String uid : createdUserIds) {
            notificationRepository.findAllByUserIdOrderByCreatedAtDesc(uid)
                    .forEach(notificationRepository::delete);
        }
        createdUserIds.clear();

        for (String email : createdUserEmails) {
            userRepository.findByEmailIgnoreCase(email).ifPresent(u -> {
                customerRepository.findByUserId(u.getId()).ifPresent(customerRepository::delete);
                userRepository.delete(u);
            });
        }
        createdUserEmails.clear();
    }

    @Test
    void fullUsedCarListingPrivacySearchEnquiryAndNineCategoryInspectionWorkflow() throws Exception {
        // 1. Seller creates listing; verify privacy & ownership
        String listingBody = """
                {
                  "brand": "Mazda",
                  "model": "CX-5",
                  "variant": "Signature AWD",
                  "manufacturingYear": 2021,
                  "kilometresDriven": 31000,
                  "fuelType": "Petrol",
                  "transmission": "Automatic",
                  "ownershipCount": 1,
                  "expectedPrice": 24500.00,
                  "location": "Portland",
                  "insuranceDetails": "Comprehensive until Nov 2027",
                  "registrationDetails": "OR-99-MZ-7721",
                  "color": "Soul Red",
                  "description": "Well maintained crossover with full dealership records and fresh brakes.",
                  "images": ["/uploads/used-cars/cx5-front.jpg"]
                }
                """;

        MvcResult listRes = mockMvc.perform(post("/api/v1/used-cars")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listingBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.workshopOwned").value(false))
                .andExpect(jsonPath("$.data.fullRegistrationDetails").value("OR-99-MZ-7721"))
                .andReturn();
        createdListingId = objectMapper.readTree(listRes.getResponse().getContentAsString())
                .get("data").get("id").asText();

        // Public view masks full registration and omits seller private contact
        mockMvc.perform(get("/api/v1/used-cars/" + createdListingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sellerFirstName").value("Clara"))
                .andExpect(jsonPath("$.data.fullRegistrationDetails").doesNotExist())
                .andExpect(jsonPath("$.data.maskedRegistration").value("OR-9****21"))
                .andExpect(jsonPath("$.data.workshopOwned").value(false));

        // Unrelated customer cannot edit or deactivate seller's listing
        mockMvc.perform(patch("/api/v1/used-cars/me/" + createdListingId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SOLD\"}"))
                .andExpect(status().isForbidden());

        // 2. Search & filters
        mockMvc.perform(get("/api/v1/used-cars")
                        .param("brand", "Mazda")
                        .param("minPrice", "20000")
                        .param("maxPrice", "30000")
                        .param("fuelType", "Petrol")
                        .param("maxKm", "35000")
                        .param("location", "Portland")
                        .param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id=='" + createdListingId + "')]").isNotEmpty());

        // 3. Buyer favourites & Test drive enquiry + Seller reply
        mockMvc.perform(post("/api/v1/used-cars/favourites/me/" + createdListingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(createdListingId));

        mockMvc.perform(delete("/api/v1/used-cars/favourites/me/" + createdListingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Seller cannot enquire own car
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        mockMvc.perform(post("/api/v1/used-cars/" + createdListingId + "/enquiries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"GENERAL_ENQUIRY\",\"message\":\"Testing self message check\"}"))
                .andExpect(status().isBadRequest());

        MvcResult enqRes = mockMvc.perform(post("/api/v1/used-cars/" + createdListingId + "/enquiries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "TEST_DRIVE",
                                  "message": "Interested in inspecting and test driving this CX-5.",
                                  "preferredTestDriveDate": "%s",
                                  "preferredContactNote": "Evening after 5pm"
                                }
                                """.formatted(tomorrow)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn();
        String enquiryId = objectMapper.readTree(enqRes.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(patch("/api/v1/used-cars/me/enquiries/" + enquiryId + "/reply")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sellerReply\":\"Confirmed for 5:30 PM tomorrow at Oakridge Plaza.\",\"status\":\"TEST_DRIVE_SCHEDULED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("TEST_DRIVE_SCHEDULED"));

        // 4. Vehicle Inspection Workflow (all 9 categories, assign mechanic, mechanic submit, admin publish)
        MvcResult inspRes = mockMvc.perform(post("/api/v1/inspections/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "listingId": "%s",
                                  "preferredDate": "%s",
                                  "requestNotes": "Full pre-purchase 9-point inspection please"
                                }
                                """.formatted(createdListingId, tomorrow)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.categoryFindings.length()").value(9))
                .andExpect(jsonPath("$.data.status").value("REQUESTED"))
                .andReturn();
        createdInspectionId = objectMapper.readTree(inspRes.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(patch("/api/v1/admin/inspections/" + createdInspectionId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mechanicId\":\"" + mech1Id + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"));

        String findingsPayload = """
                {
                  "categoryFindings": [
                    { "category": "ENGINE", "conditionRating": "GOOD", "observations": "Smooth idle, no oil leaks." },
                    { "category": "BRAKE", "conditionRating": "FAIR", "observations": "Front pads at 45% remaining." },
                    { "category": "TYRE", "conditionRating": "GOOD", "observations": "6mm tread evenly worn." },
                    { "category": "BATTERY", "conditionRating": "GOOD", "observations": "12.6V resting, 92% SOH." },
                    { "category": "AC", "conditionRating": "GOOD", "observations": "Cools to 6C at center vent." },
                    { "category": "EXTERIOR", "conditionRating": "GOOD", "observations": "Minor stone chips on hood." },
                    { "category": "INTERIOR", "conditionRating": "GOOD", "observations": "Leather clean, electronics functional." },
                    { "category": "ELECTRICAL", "conditionRating": "GOOD", "observations": "No OBD-II fault codes." },
                    { "category": "SUSPENSION", "conditionRating": "ATTENTION_NEEDED", "observations": "Slight left sway bar link play." }
                  ],
                  "inspectionPhotos": ["/uploads/inspections/undercarriage.jpg"],
                  "mechanicRemarks": "Overall sound mechanical health; replace left sway bar link soon."
                }
                """;

        // Unassigned mechanic blocked
        mockMvc.perform(post("/api/v1/inspections/mechanic/" + createdInspectionId + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mech2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(findingsPayload))
                .andExpect(status().isForbidden());

        // Assigned mechanic completes inspection
        mockMvc.perform(post("/api/v1/inspections/mechanic/" + createdInspectionId + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mech1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(findingsPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED_BY_MECHANIC"));

        // Admin reviews & publishes final inspection report
        mockMvc.perform(post("/api/v1/admin/inspections/" + createdInspectionId + "/publish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adminReviewNotes\":\"Reviewed workshop telemetry and published for buyer reference.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.disclaimer").value(containsString("does not certify")));

        // Public listing now embeds verified published inspection separately from seller description
        mockMvc.perform(get("/api/v1/used-cars/" + createdListingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishedInspection.inspectionNumber").isNotEmpty())
                .andExpect(jsonPath("$.data.publishedInspection.categoryFindings.length()").value(9))
                .andExpect(jsonPath("$.data.publishedInspection.mechanicRemarks").value(containsString("sway bar")))
                .andExpect(jsonPath("$.data.publishedInspection.disclaimer").value(not("accident-free")));

        // 5. Seller marks listing SOLD and then INACTIVE -> hidden from public search
        mockMvc.perform(patch("/api/v1/used-cars/me/" + createdListingId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SOLD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SOLD"));

        mockMvc.perform(patch("/api/v1/used-cars/me/" + createdListingId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/used-cars/" + createdListingId))
                .andExpect(status().isNotFound());
    }

    private User createTestUser(String name, String email, Role role) {
        createdUserEmails.add(email);
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPhone("+15550006666");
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
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("data").get("token").asText();
    }
}
