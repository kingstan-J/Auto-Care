package com.autocare.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        String email,

        @NotBlank(message = "Phone number is required")
        @Size(min = 7, max = 25, message = "Phone number must be between 7 and 25 characters")
        String phone,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        String password,

        @Size(max = 200, message = "Address cannot exceed 200 characters")
        String address,

        @Size(max = 100, message = "City cannot exceed 100 characters")
        String city,

        @Size(max = 30, message = "Referral code cannot exceed 30 characters")
        String referralCode
) {
    public RegisterRequest(
            String fullName,
            String email,
            String phone,
            String password,
            String address,
            String city
    ) {
        this(fullName, email, phone, password, address, city, null);
    }
}
