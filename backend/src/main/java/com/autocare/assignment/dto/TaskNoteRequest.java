package com.autocare.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TaskNoteRequest(
        @NotBlank(message = "Note cannot be blank")
        @Size(max = 800, message = "Note cannot exceed 800 characters")
        String note
) {
}
