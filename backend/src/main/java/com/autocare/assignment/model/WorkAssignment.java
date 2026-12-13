package com.autocare.assignment.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "workAssignments")
@CompoundIndexes({
        @CompoundIndex(name = "mechanic_status_idx", def = "{'mechanicId': 1, 'status': 1}"),
        @CompoundIndex(name = "jobcard_status_idx", def = "{'jobCardId': 1, 'status': 1}")
})
public class WorkAssignment extends BaseDocument {

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String jobCardId;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String bookingId;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String vehicleId;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    @Field(targetType = FieldType.OBJECT_ID)
    private String serviceId;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String departmentId;

    private String departmentName;
    private String taskTitle;
    private String taskDescription;
    private String vehicleSummary;
    private String registrationNumber;
    private BigDecimal estimatedCost = BigDecimal.ZERO;
    private int estimatedDurationMinutes;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String mechanicId;

    private String mechanicName;
    private String mechanicEmployeeCode;

    @Indexed
    private WorkAssignmentStatus status = WorkAssignmentStatus.PENDING;

    private String rejectionReason;
    private List<TaskNote> mechanicNotes = new ArrayList<>();
    private List<String> beforePhotos = new ArrayList<>();
    private List<String> afterPhotos = new ArrayList<>();
    private List<PartUsage> partsUsed = new ArrayList<>();
    private List<ReassignmentAudit> reassignmentHistory = new ArrayList<>();

    private Instant assignedAt;
    private Instant acceptedAt;
    private Instant startedAt;
    private Instant completedAt;

    public String getJobCardId() {
        return jobCardId;
    }

    public void setJobCardId(String jobCardId) {
        this.jobCardId = jobCardId;
    }

    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(String vehicleId) {
        this.vehicleId = vehicleId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getServiceId() {
        return serviceId;
    }

    public void setServiceId(String serviceId) {
        this.serviceId = serviceId;
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(String departmentId) {
        this.departmentId = departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public String getTaskTitle() {
        return taskTitle;
    }

    public void setTaskTitle(String taskTitle) {
        this.taskTitle = taskTitle;
    }

    public String getTaskDescription() {
        return taskDescription;
    }

    public void setTaskDescription(String taskDescription) {
        this.taskDescription = taskDescription;
    }

    public String getVehicleSummary() {
        return vehicleSummary;
    }

    public void setVehicleSummary(String vehicleSummary) {
        this.vehicleSummary = vehicleSummary;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    public void setEstimatedCost(BigDecimal estimatedCost) {
        this.estimatedCost = estimatedCost;
    }

    public int getEstimatedDurationMinutes() {
        return estimatedDurationMinutes;
    }

    public void setEstimatedDurationMinutes(int estimatedDurationMinutes) {
        this.estimatedDurationMinutes = estimatedDurationMinutes;
    }

    public String getMechanicId() {
        return mechanicId;
    }

    public void setMechanicId(String mechanicId) {
        this.mechanicId = mechanicId;
    }

    public String getMechanicName() {
        return mechanicName;
    }

    public void setMechanicName(String mechanicName) {
        this.mechanicName = mechanicName;
    }

    public String getMechanicEmployeeCode() {
        return mechanicEmployeeCode;
    }

    public void setMechanicEmployeeCode(String mechanicEmployeeCode) {
        this.mechanicEmployeeCode = mechanicEmployeeCode;
    }

    public WorkAssignmentStatus getStatus() {
        return status;
    }

    public void setStatus(WorkAssignmentStatus status) {
        this.status = status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public List<TaskNote> getMechanicNotes() {
        return mechanicNotes;
    }

    public void setMechanicNotes(List<TaskNote> mechanicNotes) {
        this.mechanicNotes = mechanicNotes != null ? mechanicNotes : new ArrayList<>();
    }

    public List<String> getBeforePhotos() {
        return beforePhotos;
    }

    public void setBeforePhotos(List<String> beforePhotos) {
        this.beforePhotos = beforePhotos != null ? beforePhotos : new ArrayList<>();
    }

    public List<String> getAfterPhotos() {
        return afterPhotos;
    }

    public void setAfterPhotos(List<String> afterPhotos) {
        this.afterPhotos = afterPhotos != null ? afterPhotos : new ArrayList<>();
    }

    public List<PartUsage> getPartsUsed() {
        return partsUsed;
    }

    public void setPartsUsed(List<PartUsage> partsUsed) {
        this.partsUsed = partsUsed != null ? partsUsed : new ArrayList<>();
    }

    public List<ReassignmentAudit> getReassignmentHistory() {
        return reassignmentHistory;
    }

    public void setReassignmentHistory(List<ReassignmentAudit> reassignmentHistory) {
        this.reassignmentHistory = reassignmentHistory != null ? reassignmentHistory : new ArrayList<>();
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(Instant assignedAt) {
        this.assignedAt = assignedAt;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }

    public void setAcceptedAt(Instant acceptedAt) {
        this.acceptedAt = acceptedAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
