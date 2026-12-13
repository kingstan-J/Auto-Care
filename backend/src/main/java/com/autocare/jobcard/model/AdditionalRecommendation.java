package com.autocare.jobcard.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class AdditionalRecommendation {

    private String id = UUID.randomUUID().toString();
    private String description;
    private BigDecimal estimatedCost = BigDecimal.ZERO;
    private boolean approved;
    private boolean declined;
    private Instant addedAt = Instant.now();
    private Instant customerRespondedAt;

    public AdditionalRecommendation() {
    }

    public AdditionalRecommendation(String description, BigDecimal estimatedCost, boolean approved) {
        this.id = UUID.randomUUID().toString();
        this.description = description;
        this.estimatedCost = estimatedCost != null ? estimatedCost : BigDecimal.ZERO;
        this.approved = approved;
        this.declined = false;
        this.addedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    public void setEstimatedCost(BigDecimal estimatedCost) {
        this.estimatedCost = estimatedCost;
    }

    public boolean isApproved() {
        return approved;
    }

    public void setApproved(boolean approved) {
        this.approved = approved;
    }

    public boolean isDeclined() {
        return declined;
    }

    public void setDeclined(boolean declined) {
        this.declined = declined;
    }

    public Instant getAddedAt() {
        return addedAt;
    }

    public void setAddedAt(Instant addedAt) {
        this.addedAt = addedAt;
    }

    public Instant getCustomerRespondedAt() {
        return customerRespondedAt;
    }

    public void setCustomerRespondedAt(Instant customerRespondedAt) {
        this.customerRespondedAt = customerRespondedAt;
    }
}
