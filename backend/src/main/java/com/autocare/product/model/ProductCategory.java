package com.autocare.product.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum ProductCategory {
    ENGINE_PARTS("Engine Parts"),
    ELECTRICAL_PARTS("Electrical Parts"),
    BRAKE_PARTS("Brake Parts"),
    SUSPENSION_PARTS("Suspension Parts"),
    BODY_PARTS("Body Parts"),
    INTERIOR_ACCESSORIES("Interior Accessories"),
    EXTERIOR_ACCESSORIES("Exterior Accessories"),
    CAR_CARE_PRODUCTS("Car Care Products"),
    BATTERIES("Batteries"),
    TYRES("Tyres");

    private final String displayName;

    ProductCategory(String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    public static ProductCategory fromValue(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Product category is required");
        }
        String normalized = raw.trim();
        for (ProductCategory cat : values()) {
            if (cat.name().equalsIgnoreCase(normalized)
                    || cat.displayName.equalsIgnoreCase(normalized)) {
                return cat;
            }
        }
        throw new IllegalArgumentException("Unsupported product category: " + raw);
    }
}
