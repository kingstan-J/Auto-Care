package com.autocare.location.dto;

import com.autocare.location.model.BreakdownCategory;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRoadsideRequest(
        String vehicleId,

        BreakdownCategory breakdownCategory,

        @Size(max = 25, message = "Contact number cannot exceed 25 characters")
        String contactNumber,

        @NotBlank(message = "Please describe the roadside issue")
        @Size(max = 500, message = "Issue description cannot exceed 500 characters")
        String issueDescription,

        @Size(max = 250, message = "Location label cannot exceed 250 characters")
        String locationLabel,

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
        Double latitude,

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
        Double longitude
) {
    public CreateRoadsideRequest(
            String vehicleId,
            String issueDescription,
            String locationLabel,
            Double latitude,
            Double longitude
    ) {
        this(vehicleId, BreakdownCategory.OTHER, null, issueDescription, locationLabel, latitude, longitude);
    }
}
