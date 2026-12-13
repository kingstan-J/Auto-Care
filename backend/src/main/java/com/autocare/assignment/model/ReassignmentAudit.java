package com.autocare.assignment.model;

import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.time.Instant;

public class ReassignmentAudit {

    @Field(targetType = FieldType.OBJECT_ID)
    private String previousMechanicId;
    private String previousMechanicName;

    @Field(targetType = FieldType.OBJECT_ID)
    private String newMechanicId;
    private String newMechanicName;

    private String reason;

    @Field(targetType = FieldType.OBJECT_ID)
    private String reassignedByAdminId;

    private Instant reassignedAt = Instant.now();

    public ReassignmentAudit() {
    }

    public ReassignmentAudit(
            String previousMechanicId,
            String previousMechanicName,
            String newMechanicId,
            String newMechanicName,
            String reason,
            String reassignedByAdminId
    ) {
        this.previousMechanicId = previousMechanicId;
        this.previousMechanicName = previousMechanicName;
        this.newMechanicId = newMechanicId;
        this.newMechanicName = newMechanicName;
        this.reason = reason;
        this.reassignedByAdminId = reassignedByAdminId;
        this.reassignedAt = Instant.now();
    }

    public String getPreviousMechanicId() {
        return previousMechanicId;
    }

    public void setPreviousMechanicId(String previousMechanicId) {
        this.previousMechanicId = previousMechanicId;
    }

    public String getPreviousMechanicName() {
        return previousMechanicName;
    }

    public void setPreviousMechanicName(String previousMechanicName) {
        this.previousMechanicName = previousMechanicName;
    }

    public String getNewMechanicId() {
        return newMechanicId;
    }

    public void setNewMechanicId(String newMechanicId) {
        this.newMechanicId = newMechanicId;
    }

    public String getNewMechanicName() {
        return newMechanicName;
    }

    public void setNewMechanicName(String newMechanicName) {
        this.newMechanicName = newMechanicName;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getReassignedByAdminId() {
        return reassignedByAdminId;
    }

    public void setReassignedByAdminId(String reassignedByAdminId) {
        this.reassignedByAdminId = reassignedByAdminId;
    }

    public Instant getReassignedAt() {
        return reassignedAt;
    }

    public void setReassignedAt(Instant reassignedAt) {
        this.reassignedAt = reassignedAt;
    }
}
