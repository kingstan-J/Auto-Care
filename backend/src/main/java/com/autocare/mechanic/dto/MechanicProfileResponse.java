package com.autocare.mechanic.dto;

import com.autocare.mechanic.model.MechanicProfile;
import com.autocare.user.model.User;

import java.time.Instant;
import java.util.List;

public record MechanicProfileResponse(
        String id,
        String userId,
        String fullName,
        String email,
        String phone,
        boolean active,
        String employeeCode,
        String departmentId,
        String department,
        String specialization,
        List<String> specializations,
        int experienceYears,
        String experienceSummary,
        List<String> certifications,
        String bio,
        boolean available,
        Instant createdAt
) {
    public static MechanicProfileResponse from(User user, MechanicProfile profile) {
        List<String> specs = List.of();
        if (profile != null) {
            if (profile.getSpecializations() != null && !profile.getSpecializations().isEmpty()) {
                specs = profile.getSpecializations();
            } else if (profile.getSpecialization() != null && !profile.getSpecialization().isBlank()) {
                specs = List.of(profile.getSpecialization());
            }
        }
        return new MechanicProfileResponse(
                profile != null ? profile.getId() : null,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.isActive(),
                profile != null ? profile.getEmployeeCode() : null,
                profile != null ? profile.getDepartmentId() : null,
                profile != null ? profile.getDepartment() : null,
                profile != null ? profile.getSpecialization() : null,
                specs,
                profile != null ? profile.getExperienceYears() : 0,
                profile != null ? profile.getExperienceSummary() : null,
                profile != null ? profile.getCertifications() : List.of(),
                profile != null ? profile.getBio() : null,
                profile != null && profile.isAvailable(),
                user.getCreatedAt()
        );
    }
}
