package com.autocare.booking.model;

import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;

public class BookedServiceItem {

    @Field(targetType = FieldType.OBJECT_ID)
    private String serviceId;

    @Field(targetType = FieldType.OBJECT_ID)
    private String departmentId;

    private String departmentName;
    private String serviceName;
    private BigDecimal basePrice;
    private int estimatedDurationMinutes;

    public BookedServiceItem() {
    }

    public BookedServiceItem(
            String serviceId,
            String departmentId,
            String departmentName,
            String serviceName,
            BigDecimal basePrice,
            int estimatedDurationMinutes
    ) {
        this.serviceId = serviceId;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.serviceName = serviceName;
        this.basePrice = basePrice;
        this.estimatedDurationMinutes = estimatedDurationMinutes;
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

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public int getEstimatedDurationMinutes() {
        return estimatedDurationMinutes;
    }

    public void setEstimatedDurationMinutes(int estimatedDurationMinutes) {
        this.estimatedDurationMinutes = estimatedDurationMinutes;
    }
}
