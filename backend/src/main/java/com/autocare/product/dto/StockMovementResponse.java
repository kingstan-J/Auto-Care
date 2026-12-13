package com.autocare.product.dto;

import com.autocare.product.model.StockMovement;
import com.autocare.product.model.StockMovementReason;

import java.time.Instant;

public record StockMovementResponse(
        String id,
        String productId,
        String sku,
        String productName,
        int changeQuantity,
        int previousStock,
        int newStock,
        StockMovementReason reason,
        String referenceId,
        String notes,
        Instant createdAt
) {
    public static StockMovementResponse from(StockMovement m) {
        return new StockMovementResponse(
                m.getId(),
                m.getProductId(),
                m.getSku(),
                m.getProductName(),
                m.getChangeQuantity(),
                m.getPreviousStock(),
                m.getNewStock(),
                m.getReason(),
                m.getReferenceId(),
                m.getNotes(),
                m.getCreatedAt()
        );
    }
}
