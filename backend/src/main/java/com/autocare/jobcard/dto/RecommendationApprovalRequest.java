package com.autocare.jobcard.dto;

import jakarta.validation.constraints.NotNull;

public record RecommendationApprovalRequest(
        @NotNull(message = "Approval decision is required")
        Boolean approved
) {
}
