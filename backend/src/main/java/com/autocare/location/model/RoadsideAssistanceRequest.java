package com.autocare.location.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.time.Instant;

@Document(collection = "roadsideRequests")
public class RoadsideAssistanceRequest extends BaseDocument {

    @Indexed(unique = true)
    private String requestNumber;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    private String customerName;
    private String customerPhone;

    @Field(targetType = FieldType.OBJECT_ID)
    private String vehicleId;

    private String vehicleSummary;
    private String registrationNumber;
    private BreakdownCategory breakdownCategory = BreakdownCategory.OTHER;
    private String contactNumber;
    private String issueDescription;
    private String locationLabel;
    private double latitude;
    private double longitude;
    private String googleMapsUrl;

    @Indexed
    private RoadsideAssistanceStatus status = RoadsideAssistanceStatus.REQUESTED;

    private String assignedNote;
    private Instant dispatchedAt;
    private Instant resolvedAt;

    public String getRequestNumber() {
        return requestNumber;
    }

    public void setRequestNumber(String requestNumber) {
        this.requestNumber = requestNumber;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(String vehicleId) {
        this.vehicleId = vehicleId;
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

    public String getIssueDescription() {
        return issueDescription;
    }

    public void setIssueDescription(String issueDescription) {
        this.issueDescription = issueDescription;
    }

    public String getLocationLabel() {
        return locationLabel;
    }

    public void setLocationLabel(String locationLabel) {
        this.locationLabel = locationLabel;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public String getGoogleMapsUrl() {
        return googleMapsUrl;
    }

    public void setGoogleMapsUrl(String googleMapsUrl) {
        this.googleMapsUrl = googleMapsUrl;
    }

    public RoadsideAssistanceStatus getStatus() {
        return status;
    }

    public void setStatus(RoadsideAssistanceStatus status) {
        this.status = status;
    }

    public String getAssignedNote() {
        return assignedNote;
    }

    public void setAssignedNote(String assignedNote) {
        this.assignedNote = assignedNote;
    }

    public Instant getDispatchedAt() {
        return dispatchedAt;
    }

    public void setDispatchedAt(Instant dispatchedAt) {
        this.dispatchedAt = dispatchedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public BreakdownCategory getBreakdownCategory() {
        return breakdownCategory;
    }

    public void setBreakdownCategory(BreakdownCategory breakdownCategory) {
        this.breakdownCategory = breakdownCategory;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }
}
