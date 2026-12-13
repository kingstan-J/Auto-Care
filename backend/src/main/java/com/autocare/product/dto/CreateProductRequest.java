package com.autocare.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record CreateProductRequest(
        @NotBlank(message = "SKU is required")
        @Size(max = 50, message = "SKU cannot exceed 50 characters")
        String sku,

        @NotBlank(message = "Product name is required")
        @Size(max = 150, message = "Product name cannot exceed 150 characters")
        String name,

        @NotBlank(message = "Product category is required")
        String category,

        @Size(max = 100, message = "Brand cannot exceed 100 characters")
        String brand,

        @Size(max = 300, message = "Summary cannot exceed 300 characters")
        String summary,

        @Size(max = 3000, message = "Description cannot exceed 3000 characters")
        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        BigDecimal price,

        @Min(value = 0, message = "Stock quantity cannot be negative")
        int stockQuantity,

        Boolean active,
        String imageUrl,
        List<String> images,
        Map<String, String> specs,
        boolean universalFit,

        @Valid
        List<VehicleFitmentDto> compatibleVehicles
) {
}
