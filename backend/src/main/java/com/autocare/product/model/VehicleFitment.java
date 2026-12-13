package com.autocare.product.model;

import java.util.Locale;

public class VehicleFitment {

    private String brand;
    private String model;
    private Integer yearFrom;
    private Integer yearTo;
    private String fuelType;

    public VehicleFitment() {
    }

    public VehicleFitment(String brand, String model, Integer yearFrom, Integer yearTo, String fuelType) {
        this.brand = brand;
        this.model = model;
        this.yearFrom = yearFrom;
        this.yearTo = yearTo;
        this.fuelType = fuelType;
    }

    public boolean matches(String reqBrand, String reqModel, Integer reqYear, String reqFuelType) {
        if (reqBrand != null && !reqBrand.isBlank()) {
            if (brand == null || !brand.trim().equalsIgnoreCase(reqBrand.trim())) {
                return false;
            }
        }
        if (reqModel != null && !reqModel.isBlank()) {
            if (model == null || !model.trim().toLowerCase(Locale.ROOT)
                    .contains(reqModel.trim().toLowerCase(Locale.ROOT))) {
                return false;
            }
        }
        if (reqYear != null) {
            if (yearFrom != null && reqYear < yearFrom) {
                return false;
            }
            if (yearTo != null && reqYear > yearTo) {
                return false;
            }
            if (yearFrom == null && yearTo == null) {
                return false;
            }
        }
        if (reqFuelType != null && !reqFuelType.isBlank()) {
            if (fuelType == null || fuelType.isBlank()) {
                return false;
            }
            if (!"Any".equalsIgnoreCase(fuelType.trim())
                    && !fuelType.trim().equalsIgnoreCase(reqFuelType.trim())) {
                return false;
            }
        }
        return true;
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

    public Integer getYearFrom() {
        return yearFrom;
    }

    public void setYearFrom(Integer yearFrom) {
        this.yearFrom = yearFrom;
    }

    public Integer getYearTo() {
        return yearTo;
    }

    public void setYearTo(Integer yearTo) {
        this.yearTo = yearTo;
    }

    public String getFuelType() {
        return fuelType;
    }

    public void setFuelType(String fuelType) {
        this.fuelType = fuelType;
    }
}
