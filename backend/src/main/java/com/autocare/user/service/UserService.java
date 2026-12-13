package com.autocare.user.service;

import com.autocare.booking.model.BookingStatus;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.mechanic.repository.MechanicProfileRepository;
import com.autocare.user.dto.AdminDashboardResponse;
import com.autocare.user.dto.ChangePasswordRequest;
import com.autocare.user.dto.UpdateOwnProfileRequest;
import com.autocare.user.dto.UserSummaryResponse;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final BookingRepository bookingRepository;
    private final JobCardRepository jobCardRepository;
    private final PasswordEncoder passwordEncoder;
    private final MongoTemplate mongoTemplate;

    public UserService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            MechanicProfileRepository mechanicProfileRepository,
            BookingRepository bookingRepository,
            JobCardRepository jobCardRepository,
            PasswordEncoder passwordEncoder,
            MongoTemplate mongoTemplate
    ) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.bookingRepository = bookingRepository;
        this.jobCardRepository = jobCardRepository;
        this.passwordEncoder = passwordEncoder;
        this.mongoTemplate = mongoTemplate;
    }

    public User getById(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
    }

    public UserSummaryResponse getOwnSummary(String userId) {
        return UserSummaryResponse.from(getById(userId));
    }

    public UserSummaryResponse updateOwnProfile(String userId, UpdateOwnProfileRequest request) {
        User user = getById(userId);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone().trim());
        return UserSummaryResponse.from(userRepository.save(user));
    }

    public void changeOwnPassword(String userId, ChangePasswordRequest request) {
        User user = getById(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect", HttpStatus.BAD_REQUEST);
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.incrementTokenVersion();
        userRepository.save(user);
    }

    public UserSummaryResponse setAccountActiveStatus(String targetUserId, String actingAdminId, boolean active) {
        if (targetUserId.equals(actingAdminId) && !active) {
            throw new BusinessException("Administrators cannot deactivate their own account", HttpStatus.BAD_REQUEST);
        }
        User user = getById(targetUserId);
        user.setActive(active);
        if (!active) {
            user.incrementTokenVersion();
        }
        return UserSummaryResponse.from(userRepository.save(user));
    }

    public AdminDashboardResponse getAdminDashboardStats() {
        long totalCustomers = Math.max(customerRepository.count(), userRepository.countByRole(Role.CUSTOMER));
        long totalMechanics = Math.max(mechanicProfileRepository.count(), userRepository.countByRole(Role.MECHANIC));
        long activeMechanics = userRepository.countByRoleAndActiveTrue(Role.MECHANIC);

        long todaysBookings = bookingRepository.countByScheduledDateAndStatusNot(
                LocalDate.now(),
                BookingStatus.CANCELLED
        );
        long pendingJobs = jobCardRepository.countByStatusIn(List.of(
                JobCardStatus.OPEN,
                JobCardStatus.IN_PROGRESS,
                JobCardStatus.ON_HOLD,
                JobCardStatus.READY_FOR_DELIVERY
        ));
        long completedJobs = jobCardRepository.countByStatus(JobCardStatus.COMPLETED);

        BigDecimal revenue = computeTotalPaidRevenue();

        return new AdminDashboardResponse(
                totalCustomers,
                totalMechanics,
                activeMechanics,
                todaysBookings,
                pendingJobs,
                completedJobs,
                revenue
        );
    }

    private BigDecimal computeTotalPaidRevenue() {
        List<Document> paidDocs = mongoTemplate.find(
                Query.query(Criteria.where("status").is("PAID")),
                Document.class,
                "payments"
        );
        BigDecimal total = BigDecimal.ZERO;
        for (Document doc : paidDocs) {
            Object amount = doc.get("amount");
            if (amount instanceof Number num) {
                total = total.add(BigDecimal.valueOf(num.doubleValue()));
            }
        }
        return total;
    }
}
