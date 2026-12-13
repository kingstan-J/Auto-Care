package com.autocare.inspection.model;

public class InspectionCategoryObservation {

    private InspectionCategory category;
    private ConditionRating conditionRating = ConditionRating.NOT_INSPECTED;
    private String observations;

    public InspectionCategoryObservation() {
    }

    public InspectionCategoryObservation(
            InspectionCategory category,
            ConditionRating conditionRating,
            String observations
    ) {
        this.category = category;
        this.conditionRating = conditionRating != null ? conditionRating : ConditionRating.NOT_INSPECTED;
        this.observations = observations;
    }

    public InspectionCategory getCategory() {
        return category;
    }

    public void setCategory(InspectionCategory category) {
        this.category = category;
    }

    public ConditionRating getConditionRating() {
        return conditionRating;
    }

    public void setConditionRating(ConditionRating conditionRating) {
        this.conditionRating = conditionRating;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }
}
