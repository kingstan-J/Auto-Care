package com.autocare.customer.dto;

import com.autocare.customer.model.Customer;
import com.autocare.user.model.User;

import java.time.Instant;

public record CustomerProfileResponse(
        String id,
        String userId,
        String fullName,
        String email,
        String phone,
        boolean active,
        String address,
        String city,
        String preferredContactMethod,
        String emergencyContact,
        String notes,
        Instant createdAt
) {
    public static CustomerProfileResponse from(User user, Customer customer) {
        return new CustomerProfileResponse(
                customer != null ? customer.getId() : null,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.isActive(),
                customer != null ? customer.getAddress() : null,
                customer != null ? customer.getCity() : null,
                customer != null ? customer.getPreferredContactMethod() : "EMAIL",
                customer != null ? customer.getEmergencyContact() : null,
                customer != null ? customer.getNotes() : null,
                user.getCreatedAt()
        );
    }
}
