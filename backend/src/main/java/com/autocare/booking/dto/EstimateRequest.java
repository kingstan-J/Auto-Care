package com.autocare.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record EstimateRequest(
        @NotEmpty(message = "Select at least one service to estimate")
        List<@NotBlank String> serviceIds,
        boolean inspectionRequested
) {
}
