package com.autocare.jobcard.model;

import com.autocare.booking.model.BookedServiceItem;
import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "jobCards")
public class JobCard extends BaseDocument {

    @Indexed(unique = true)
    private String jobCardNumber;

    @Indexed(unique = true)
    @Field(targetType = FieldType.OBJECT_ID)
    private String bookingId;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String vehicleId;

    private String customerName;
    private String customerEmail;
    private String customerPhone;

    private String vehicleBrand;
    private String vehicleModel;
    private int vehicleYear;
    private String registrationNumber;
    private long kilometresDriven;

    private String customerComplaints;
    private String initialInspectionNotes;

    private List<BookedServiceItem> selectedServices = new ArrayList<>();
    private List<AdditionalRecommendation> additionalRecommendations = new ArrayList<>();

    private BigDecimal estimatedServiceCost = BigDecimal.ZERO;
    private BigDecimal additionalPartsCost = BigDecimal.ZERO;
    private BigDecimal totalEstimatedCost = BigDecimal.ZERO;

    @Indexed
    private JobCardStatus status = JobCardStatus.OPEN;

    private LocalDate estimatedCompletionDate;
    private Instant deliveredAt;

    @Field(targetType = FieldType.OBJECT_ID)
    private String deliveryConfirmedByAdminId;

    public String getJobCardNumber() {
        return jobCardNumber;
    }

    public void setJobCardNumber(String jobCardNumber) {
        this.jobCardNumber = jobCardNumber;
    }

    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(String vehicleId) {
        this.vehicleId = vehicleId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getVehicleBrand() {
        return vehicleBrand;
    }

    public void setVehicleBrand(String vehicleBrand) {
        this.vehicleBrand = vehicleBrand;
    }

    public String getVehicleModel() {
        return vehicleModel;
    }

    public void setVehicleModel(String vehicleModel) {
        this.vehicleModel = vehicleModel;
    }

    public int getVehicleYear() {
        return vehicleYear;
    }

    public void setVehicleYear(int vehicleYear) {
        this.vehicleYear = vehicleYear;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public long getKilometresDriven() {
        return kilometresDriven;
    }

    public void setKilometresDriven(long kilometresDriven) {
        this.kilometresDriven = kilometresDriven;
    }

    public String getCustomerComplaints() {
        return customerComplaints;
    }

    public void setCustomerComplaints(String customerComplaints) {
        this.customerComplaints = customerComplaints;
    }

    public String getInitialInspectionNotes() {
        return initialInspectionNotes;
    }

    public void setInitialInspectionNotes(String initialInspectionNotes) {
        this.initialInspectionNotes = initialInspectionNotes;
    }

    public List<BookedServiceItem> getSelectedServices() {
        return selectedServices;
    }

    public void setSelectedServices(List<BookedServiceItem> selectedServices) {
        this.selectedServices = selectedServices != null ? selectedServices : new ArrayList<>();
    }

    public List<AdditionalRecommendation> getAdditionalRecommendations() {
        return additionalRecommendations;
    }

    public void setAdditionalRecommendations(List<AdditionalRecommendation> additionalRecommendations) {
        this.additionalRecommendations = additionalRecommendations != null ? additionalRecommendations : new ArrayList<>();
    }

    public BigDecimal getEstimatedServiceCost() {
        return estimatedServiceCost;
    }

    public void setEstimatedServiceCost(BigDecimal estimatedServiceCost) {
        this.estimatedServiceCost = estimatedServiceCost;
    }

    public BigDecimal getAdditionalPartsCost() {
        return additionalPartsCost;
    }

    public void setAdditionalPartsCost(BigDecimal additionalPartsCost) {
        this.additionalPartsCost = additionalPartsCost;
    }

    public BigDecimal getTotalEstimatedCost() {
        return totalEstimatedCost;
    }

    public void setTotalEstimatedCost(BigDecimal totalEstimatedCost) {
        this.totalEstimatedCost = totalEstimatedCost;
    }

    public JobCardStatus getStatus() {
        return status;
    }

    public void setStatus(JobCardStatus status) {
        this.status = status;
    }

    public LocalDate getEstimatedCompletionDate() {
        return estimatedCompletionDate;
    }

    public void setEstimatedCompletionDate(LocalDate estimatedCompletionDate) {
        this.estimatedCompletionDate = estimatedCompletionDate;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public String getDeliveryConfirmedByAdminId() {
        return deliveryConfirmedByAdminId;
    }

    public void setDeliveryConfirmedByAdminId(String deliveryConfirmedByAdminId) {
        this.deliveryConfirmedByAdminId = deliveryConfirmedByAdminId;
    }
}
