package com.autocare.product.dto;

import com.autocare.product.model.Product;
import com.autocare.product.model.VehicleFitment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductResponse(
        String id,
        String sku,
        String name,
        String category,
        String brand,
        String summary,
        String description,
        BigDecimal price,
        int stockQuantity,
        boolean active,
        String imageUrl,
        List<String> images,
        Map<String, String> specs,
        boolean universalFit,
        List<VehicleFitmentDto> compatibleVehicles,
        boolean hasVerifiedFitment,
        boolean soldByWorkshop,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductResponse from(Product product) {
        List<VehicleFitment> fitments = product.getCompatibleVehicles() != null
                ? product.getCompatibleVehicles()
                : List.of();
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getCategory() != null ? product.getCategory().getDisplayName() : null,
                product.getBrand(),
                product.getSummary(),
                product.getDescription(),
                product.getPrice(),
                product.getStockQuantity(),
                product.isActive(),
                product.getImageUrl(),
                product.getImages(),
                product.getSpecs(),
                product.isUniversalFit(),
                fitments.stream().map(VehicleFitmentDto::from).toList(),
                !fitments.isEmpty(),
                product.isSoldByWorkshop(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
