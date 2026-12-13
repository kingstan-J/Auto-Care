package com.autocare.mechanic.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateMechanicRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Provide a valid email address")
        String email,

        @NotBlank(message = "Phone number is required")
        @Size(min = 7, max = 25, message = "Phone number must be between 7 and 25 characters")
        String phone,

        @NotBlank(message = "Initial password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        String password,

        @Size(max = 30, message = "Employee code cannot exceed 30 characters")
        String employeeCode,

        String departmentId,

        @Size(max = 100, message = "Department cannot exceed 100 characters")
        String department,

        @Size(max = 100, message = "Specialization cannot exceed 100 characters")
        String specialization,

        List<String> specializations,

        @Min(value = 0, message = "Experience years cannot be negative")
        @Max(value = 60, message = "Experience years cannot exceed 60")
        int experienceYears,

        @Size(max = 400, message = "Experience summary cannot exceed 400 characters")
        String experienceSummary,

        List<String> certifications,

        @Size(max = 500, message = "Bio cannot exceed 500 characters")
        String bio,

        boolean available
) {
}
