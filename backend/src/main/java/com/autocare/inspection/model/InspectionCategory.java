package com.autocare.inspection.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum InspectionCategory {
    ENGINE("Engine Condition"),
    BRAKE("Brake Condition"),
    TYRE("Tyre Condition"),
    BATTERY("Battery Condition"),
    AC("AC Condition"),
    EXTERIOR("Exterior Condition"),
    INTERIOR("Interior Condition"),
    ELECTRICAL("Electrical Condition"),
    SUSPENSION("Suspension Condition");

    private final String label;

    InspectionCategory(String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    public static InspectionCategory fromValue(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Inspection category is required");
        }
        String norm = raw.trim();
        for (InspectionCategory cat : values()) {
            if (cat.name().equalsIgnoreCase(norm) || cat.label.equalsIgnoreCase(norm)) {
                return cat;
            }
        }
        throw new IllegalArgumentException("Unknown inspection category: " + raw);
    }
}
