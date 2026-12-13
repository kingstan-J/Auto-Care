package com.autocare.ai.damage.model;

public class DetectedDamageArea {

    private DamageType damageType = DamageType.OTHER;
    private String panelLocation;
    private String description;
    private double confidencePercent;
    private String severity;
    private String boundingBox;

    public DetectedDamageArea() {
    }

    public DetectedDamageArea(
            DamageType damageType,
            String panelLocation,
            String description,
            double confidencePercent,
            String severity,
            String boundingBox
    ) {
        this.damageType = damageType;
        this.panelLocation = panelLocation;
        this.description = description;
        this.confidencePercent = confidencePercent;
        this.severity = severity;
        this.boundingBox = boundingBox;
    }

    public DamageType getDamageType() {
        return damageType;
    }

    public void setDamageType(DamageType damageType) {
        this.damageType = damageType;
    }

    public String getPanelLocation() {
        return panelLocation;
    }

    public void setPanelLocation(String panelLocation) {
        this.panelLocation = panelLocation;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getConfidencePercent() {
        return confidencePercent;
    }

    public void setConfidencePercent(double confidencePercent) {
        this.confidencePercent = confidencePercent;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getBoundingBox() {
        return boundingBox;
    }

    public void setBoundingBox(String boundingBox) {
        this.boundingBox = boundingBox;
    }
}
