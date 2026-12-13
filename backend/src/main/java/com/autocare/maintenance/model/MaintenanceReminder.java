package com.autocare.maintenance.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.time.LocalDate;

@Document(collection = "maintenanceReminders")
public class MaintenanceReminder extends BaseDocument {

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String vehicleId;

    private String vehicleSummary;
    private String registrationNumber;
    private MaintenanceType type = MaintenanceType.ENGINE_OIL_CHANGE;
    private String title;
    private long lastServiceOdometerKm;
    private int intervalKm = 10000;
    private long nextDueOdometerKm;
    private LocalDate lastServiceDate = LocalDate.now();
    private int intervalDays = 180;
    private LocalDate nextDueDate;
    private boolean active = true;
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

    public MaintenanceType getType() {
        return type;
    }

    public void setType(MaintenanceType type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public long getLastServiceOdometerKm() {
        return lastServiceOdometerKm;
    }

    public void setLastServiceOdometerKm(long lastServiceOdometerKm) {
        this.lastServiceOdometerKm = lastServiceOdometerKm;
    }

    public int getIntervalKm() {
        return intervalKm;
    }

    public void setIntervalKm(int intervalKm) {
        this.intervalKm = intervalKm;
    }

    public long getNextDueOdometerKm() {
        return nextDueOdometerKm;
    }

    public void setNextDueOdometerKm(long nextDueOdometerKm) {
        this.nextDueOdometerKm = nextDueOdometerKm;
    }

    public LocalDate getLastServiceDate() {
        return lastServiceDate;
    }

    public void setLastServiceDate(LocalDate lastServiceDate) {
        this.lastServiceDate = lastServiceDate;
    }

    public int getIntervalDays() {
        return intervalDays;
    }

    public void setIntervalDays(int intervalDays) {
        this.intervalDays = intervalDays;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public void setNextDueDate(LocalDate nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
