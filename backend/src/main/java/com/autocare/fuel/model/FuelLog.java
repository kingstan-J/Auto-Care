package com.autocare.fuel.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.LocalDate;

@Document(collection = "fuelLogs")
public class FuelLog extends BaseDocument {

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String vehicleId;

    private String vehicleSummary;
    private String registrationNumber;
    private long previousOdometerKm;
    private long currentOdometerKm;
    private long distanceTravelledKm;
    private BigDecimal fuelQuantityLitres = BigDecimal.ZERO;
    private BigDecimal fuelPricePerLitre = BigDecimal.ZERO;
    private BigDecimal totalFuelExpense = BigDecimal.ZERO;
    private BigDecimal mileageKmPerLitre = BigDecimal.ZERO;
    private BigDecimal expensePerKm = BigDecimal.ZERO;
    private LocalDate fuelDate = LocalDate.now();
    private String notes;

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

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public long getPreviousOdometerKm() {
        return previousOdometerKm;
    }

    public void setPreviousOdometerKm(long previousOdometerKm) {
        this.previousOdometerKm = previousOdometerKm;
    }

    public long getCurrentOdometerKm() {
        return currentOdometerKm;
    }

    public void setCurrentOdometerKm(long currentOdometerKm) {
        this.currentOdometerKm = currentOdometerKm;
    }

    public long getDistanceTravelledKm() {
        return distanceTravelledKm;
    }

    public void setDistanceTravelledKm(long distanceTravelledKm) {
        this.distanceTravelledKm = distanceTravelledKm;
    }

    public BigDecimal getFuelQuantityLitres() {
        return fuelQuantityLitres;
    }

    public void setFuelQuantityLitres(BigDecimal fuelQuantityLitres) {
        this.fuelQuantityLitres = fuelQuantityLitres;
    }

    public BigDecimal getFuelPricePerLitre() {
        return fuelPricePerLitre;
    }

    public void setFuelPricePerLitre(BigDecimal fuelPricePerLitre) {
        this.fuelPricePerLitre = fuelPricePerLitre;
    }

    public BigDecimal getTotalFuelExpense() {
        return totalFuelExpense;
    }

    public void setTotalFuelExpense(BigDecimal totalFuelExpense) {
        this.totalFuelExpense = totalFuelExpense;
    }

    public BigDecimal getMileageKmPerLitre() {
        return mileageKmPerLitre;
    }

    public void setMileageKmPerLitre(BigDecimal mileageKmPerLitre) {
        this.mileageKmPerLitre = mileageKmPerLitre;
    }

    public BigDecimal getExpensePerKm() {
        return expensePerKm;
    }

    public void setExpensePerKm(BigDecimal expensePerKm) {
        this.expensePerKm = expensePerKm;
    }

    public LocalDate getFuelDate() {
        return fuelDate;
    }

    public void setFuelDate(LocalDate fuelDate) {
        this.fuelDate = fuelDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
