package com.autocare.mechanic.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateMechanicRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @NotBlank(message = "Phone number is required")
        @Size(min = 7, max = 25, message = "Phone number must be between 7 and 25 characters")
        String phone,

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
