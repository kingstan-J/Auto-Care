package com.autocare.auth.dto;

import com.autocare.user.dto.UserSummaryResponse;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserSummaryResponse user
) {
}
