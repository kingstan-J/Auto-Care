package com.autocare.inspection.dto;

import com.autocare.inspection.model.ConditionRating;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UpdateInspectionFindingsRequest(
        @Valid
        List<CategoryFindingInput> categoryFindings,

        List<String> inspectionPhotos,
        String mechanicRemarks
) {
    public record CategoryFindingInput(
            @NotBlank(message = "Category is required")
            String category,

            @NotNull(message = "Condition rating is required")
            ConditionRating conditionRating,

            String observations
    ) {
    }
}
