package com.autocare.inspection.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "vehicleInspections")
public class VehicleInspection extends BaseDocument {

    public static final String DEFAULT_DISCLAIMER =
            "Verified workshop inspection findings reflect physical and mechanical condition observed at the time of inspection only. AutoCare does not certify any used vehicle as accident-free or mechanically perfect.";

    @Indexed(unique = true)
    private String inspectionNumber;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String listingId;

    private String listingCode;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String requesterId;

    private String requesterName;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String assignedMechanicId;

    private String assignedMechanicName;

    private String brand;
    private String model;
    private String variant;
    private int manufacturingYear;
    private long kilometresDriven;
    private String registrationMasked;

    private String requestNotes;
    private LocalDate preferredDate;

    private List<InspectionCategoryObservation> categoryFindings = new ArrayList<>();
    private List<String> inspectionPhotos = new ArrayList<>();
    private String mechanicRemarks;
    private String adminReviewNotes;
    private String disclaimer = DEFAULT_DISCLAIMER;

    @Indexed
    private InspectionStatus status = InspectionStatus.REQUESTED;

    private Instant completedByMechanicAt;
    private Instant publishedAt;

    public String getInspectionNumber() {
        return inspectionNumber;
    }

    public void setInspectionNumber(String inspectionNumber) {
        this.inspectionNumber = inspectionNumber;
    }

    public String getListingId() {
        return listingId;
    }

    public void setListingId(String listingId) {
        this.listingId = listingId;
    }

    public String getListingCode() {
        return listingCode;
    }

    public void setListingCode(String listingCode) {
        this.listingCode = listingCode;
    }

    public String getRequesterId() {
        return requesterId;
    }

    public void setRequesterId(String requesterId) {
        this.requesterId = requesterId;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public void setRequesterName(String requesterName) {
        this.requesterName = requesterName;
    }

    public String getAssignedMechanicId() {
        return assignedMechanicId;
    }

    public void setAssignedMechanicId(String assignedMechanicId) {
        this.assignedMechanicId = assignedMechanicId;
    }

    public String getAssignedMechanicName() {
        return assignedMechanicName;
    }

    public void setAssignedMechanicName(String assignedMechanicName) {
        this.assignedMechanicName = assignedMechanicName;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getVariant() {
        return variant;
    }

    public void setVariant(String variant) {
        this.variant = variant;
    }

    public int getManufacturingYear() {
        return manufacturingYear;
    }

    public void setManufacturingYear(int manufacturingYear) {
        this.manufacturingYear = manufacturingYear;
    }

    public long getKilometresDriven() {
        return kilometresDriven;
    }

    public void setKilometresDriven(long kilometresDriven) {
        this.kilometresDriven = kilometresDriven;
    }

    public String getRegistrationMasked() {
        return registrationMasked;
    }

    public void setRegistrationMasked(String registrationMasked) {
        this.registrationMasked = registrationMasked;
    }

    public String getRequestNotes() {
        return requestNotes;
    }

    public void setRequestNotes(String requestNotes) {
        this.requestNotes = requestNotes;
    }

    public LocalDate getPreferredDate() {
        return preferredDate;
    }

    public void setPreferredDate(LocalDate preferredDate) {
        this.preferredDate = preferredDate;
    }

    public List<InspectionCategoryObservation> getCategoryFindings() {
        return categoryFindings;
    }

    public void setCategoryFindings(List<InspectionCategoryObservation> categoryFindings) {
        this.categoryFindings = categoryFindings != null ? categoryFindings : new ArrayList<>();
    }

    public List<String> getInspectionPhotos() {
        return inspectionPhotos;
    }

    public void setInspectionPhotos(List<String> inspectionPhotos) {
        this.inspectionPhotos = inspectionPhotos != null ? inspectionPhotos : new ArrayList<>();
    }

    public String getMechanicRemarks() {
        return mechanicRemarks;
    }

    public void setMechanicRemarks(String mechanicRemarks) {
        this.mechanicRemarks = mechanicRemarks;
    }

    public String getAdminReviewNotes() {
        return adminReviewNotes;
    }

    public void setAdminReviewNotes(String adminReviewNotes) {
        this.adminReviewNotes = adminReviewNotes;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public void setDisclaimer(String disclaimer) {
        this.disclaimer = disclaimer;
    }

    public InspectionStatus getStatus() {
        return status;
    }

    public void setStatus(InspectionStatus status) {
        this.status = status;
    }

    public Instant getCompletedByMechanicAt() {
        return completedByMechanicAt;
    }

    public void setCompletedByMechanicAt(Instant completedByMechanicAt) {
        this.completedByMechanicAt = completedByMechanicAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }
}
