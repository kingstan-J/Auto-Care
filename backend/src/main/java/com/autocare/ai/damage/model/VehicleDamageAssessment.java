package com.autocare.ai.damage.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.util.ArrayList;
import java.util.List;

@Document(collection = "damageAssessments")
public class VehicleDamageAssessment extends BaseDocument {

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    @Field(targetType = FieldType.OBJECT_ID)
    private String vehicleId;

    private String vehicleSummary;
    private String imageUrl;
    private String customerNotes;
    private String analysisStatus;
    private String providerName;
    private String summary;
    private String disclaimer;
    private boolean costQuoteGenerated = false;
    private List<DetectedDamageArea> detectedAreas = new ArrayList<>();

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

    public String getVehicleSummary() {
        return vehicleSummary;
    }

    public void setVehicleSummary(String vehicleSummary) {
        this.vehicleSummary = vehicleSummary;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getCustomerNotes() {
        return customerNotes;
    }

    public void setCustomerNotes(String customerNotes) {
        this.customerNotes = customerNotes;
    }

    public String getAnalysisStatus() {
        return analysisStatus;
    }

    public void setAnalysisStatus(String analysisStatus) {
        this.analysisStatus = analysisStatus;
    }

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public void setDisclaimer(String disclaimer) {
        this.disclaimer = disclaimer;
    }

    public boolean isCostQuoteGenerated() {
        return costQuoteGenerated;
    }

    public void setCostQuoteGenerated(boolean costQuoteGenerated) {
        this.costQuoteGenerated = costQuoteGenerated;
    }

    public List<DetectedDamageArea> getDetectedAreas() {
        return detectedAreas;
    }

    public void setDetectedAreas(List<DetectedDamageArea> detectedAreas) {
        this.detectedAreas = detectedAreas;
    }
}
