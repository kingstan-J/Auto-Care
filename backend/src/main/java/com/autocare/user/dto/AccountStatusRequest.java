package com.autocare.user.dto;

import jakarta.validation.constraints.NotNull;

public record AccountStatusRequest(
        @NotNull(message = "Active status flag is required")
        Boolean active
) {
}
