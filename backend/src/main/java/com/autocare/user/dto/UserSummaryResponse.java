package com.autocare.user.dto;

import com.autocare.user.model.Role;
import com.autocare.user.model.User;

import java.time.Instant;

public record UserSummaryResponse(
        String id,
        String fullName,
        String email,
        String phone,
        Role role,
        boolean active,
        Instant createdAt
) {
    public static UserSummaryResponse from(User user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt()
        );
    }
}
