package com.autocare.customer.service;

import com.autocare.booking.repository.BookingRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.customer.dto.CustomerDashboardResponse;
import com.autocare.customer.dto.CustomerProfileResponse;
import com.autocare.customer.dto.UpdateCustomerProfileRequest;
import com.autocare.customer.model.Customer;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.invoice.repository.InvoiceRepository;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.autocare.vehicle.repository.VehicleRepository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final JobCardRepository jobCardRepository;
    private final InvoiceRepository invoiceRepository;
    private final MongoTemplate mongoTemplate;

    public CustomerService(
            CustomerRepository customerRepository,
            UserRepository userRepository,
            VehicleRepository vehicleRepository,
            BookingRepository bookingRepository,
            JobCardRepository jobCardRepository,
            InvoiceRepository invoiceRepository,
            MongoTemplate mongoTemplate
    ) {
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.bookingRepository = bookingRepository;
        this.jobCardRepository = jobCardRepository;
        this.invoiceRepository = invoiceRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public CustomerProfileResponse getOwnProfile(String userId) {
        User user = findCustomerUser(userId);
        Customer customer = customerRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultProfile(userId));
        return CustomerProfileResponse.from(user, customer);
    }

    public CustomerProfileResponse updateOwnProfile(String userId, UpdateCustomerProfileRequest request) {
        User user = findCustomerUser(userId);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone().trim());
        userRepository.save(user);

        Customer customer = customerRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultProfile(userId));
        customer.setAddress(trimToNull(request.address()));
        customer.setCity(trimToNull(request.city()));
        if (request.preferredContactMethod() != null && !request.preferredContactMethod().isBlank()) {
            customer.setPreferredContactMethod(request.preferredContactMethod().trim().toUpperCase());
        }
        customer.setEmergencyContact(trimToNull(request.emergencyContact()));
        Customer saved = customerRepository.save(customer);

        return CustomerProfileResponse.from(user, saved);
    }

    public CustomerDashboardResponse getDashboardSummary(String userId) {
        long vehicles = vehicleRepository.countByCustomerId(userId);
        long bookings = bookingRepository.countByCustomerId(userId);
        long serviceHistory = jobCardRepository.countByCustomerIdAndStatus(userId, JobCardStatus.COMPLETED);
        long orders = countByUserReference("orders", userId);
        long usedCars = countByUserReference("usedCarListings", userId);
        long invoices = invoiceRepository.countByCustomerId(userId);

        return new CustomerDashboardResponse(vehicles, bookings, serviceHistory, orders, usedCars, invoices);
    }

    public List<CustomerProfileResponse> listAllCustomers(String searchQuery) {
        String normalized = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);
        return userRepository.findAllByRoleOrderByCreatedAtDesc(Role.CUSTOMER).stream()
                .map(user -> CustomerProfileResponse.from(
                        user,
                        customerRepository.findByUserId(user.getId()).orElse(null)
                ))
                .filter(c -> normalized.isEmpty()
                        || (c.fullName() != null && c.fullName().toLowerCase(Locale.ROOT).contains(normalized))
                        || (c.email() != null && c.email().toLowerCase(Locale.ROOT).contains(normalized))
                        || (c.phone() != null && c.phone().toLowerCase(Locale.ROOT).contains(normalized))
                        || (c.city() != null && c.city().toLowerCase(Locale.ROOT).contains(normalized)))
                .toList();
    }

    public CustomerProfileResponse getCustomerByUserId(String userId) {
        User user = findCustomerUser(userId);
        Customer customer = customerRepository.findByUserId(userId).orElse(null);
        return CustomerProfileResponse.from(user, customer);
    }

    public CustomerProfileResponse updateCustomerStatus(String userId, boolean active) {
        User user = findCustomerUser(userId);
        user.setActive(active);
        if (!active) {
            user.incrementTokenVersion();
        }
        User saved = userRepository.save(user);
        Customer customer = customerRepository.findByUserId(userId).orElse(null);
        return CustomerProfileResponse.from(saved, customer);
    }

    public Customer createProfileForUser(String userId, String address, String city) {
        return customerRepository.findByUserId(userId).orElseGet(() -> {
            Customer legacy = mongoTemplate.findOne(
                    Query.query(Criteria.where("userId").is(userId)),
                    Customer.class
            );
            Customer customer = legacy != null ? legacy : new Customer();
            customer.setUserId(userId);
            if (customer.getAddress() == null) customer.setAddress(trimToNull(address));
            if (customer.getCity() == null) customer.setCity(trimToNull(city));
            return customerRepository.save(customer);
        });
    }

    private Customer createDefaultProfile(String userId) {
        Customer customer = new Customer();
        customer.setUserId(userId);
        return customerRepository.save(customer);
    }

    private User findCustomerUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));
        if (user.getRole() != Role.CUSTOMER) {
            throw new BusinessException("Requested user is not a customer account", HttpStatus.BAD_REQUEST);
        }
        return user;
    }

    private long countByUserReference(String collection, String userId) {
        return mongoTemplate.count(Query.query(userReferenceCriteria(userId)), collection);
    }

    private Criteria userReferenceCriteria(String userId) {
        return new Criteria().orOperator(
                Criteria.where("customerId").is(userId),
                Criteria.where("userId").is(userId),
                Criteria.where("sellerId").is(userId)
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
