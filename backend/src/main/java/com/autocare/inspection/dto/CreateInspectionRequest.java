package com.autocare.inspection.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateInspectionRequest(
        String listingId,
        String brand,
        String model,
        String variant,
        Integer manufacturingYear,
        Long kilometresDriven,
        String registrationNumber,
        LocalDate preferredDate,

        @Size(max = 500, message = "Notes cannot exceed 500 characters")
        String requestNotes
) {
}
