package com.autocare.assignment.model;

import java.math.BigDecimal;

public class PartUsage {

    private String partName;
    private String partNumber;
    private int quantity = 1;
    private BigDecimal unitCost = BigDecimal.ZERO;

    public PartUsage() {
    }

    public PartUsage(String partName, String partNumber, int quantity, BigDecimal unitCost) {
        this.partName = partName;
        this.partNumber = partNumber;
        this.quantity = quantity;
        this.unitCost = unitCost != null ? unitCost : BigDecimal.ZERO;
    }

    public String getPartName() {
        return partName;
    }

    public void setPartName(String partName) {
        this.partName = partName;
    }

    public String getPartNumber() {
        return partNumber;
    }

    public void setPartNumber(String partNumber) {
        this.partNumber = partNumber;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }
}
