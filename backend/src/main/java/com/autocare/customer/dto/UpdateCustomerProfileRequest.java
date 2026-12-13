package com.autocare.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateCustomerProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @NotBlank(message = "Phone number is required")
        @Size(min = 7, max = 25, message = "Phone number must be between 7 and 25 characters")
        String phone,

        @Size(max = 200, message = "Address cannot exceed 200 characters")
        String address,

        @Size(max = 100, message = "City cannot exceed 100 characters")
        String city,

        @Size(max = 20, message = "Preferred contact method cannot exceed 20 characters")
        String preferredContactMethod,

        @Size(max = 100, message = "Emergency contact cannot exceed 100 characters")
        String emergencyContact
) {
}
