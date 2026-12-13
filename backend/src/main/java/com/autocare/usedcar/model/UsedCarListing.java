package com.autocare.usedcar.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "usedCarListings")
public class UsedCarListing extends BaseDocument {

    @Indexed(unique = true)
    private String listingCode;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String sellerId;

    private String sellerName;
    private String sellerCity;

    private String title;
    private String brand;
    private String model;
    private String variant;
    private int manufacturingYear;
    private long kilometresDriven;
    private String fuelType;
    private String transmission;
    private int ownershipCount = 1;
    private BigDecimal expectedPrice = BigDecimal.ZERO;
    private String location;
    private String insuranceDetails;
    private String registrationDetails;
    private String color;
    private String description;
    private List<String> images = new ArrayList<>();

    @Indexed
    private UsedCarListingStatus status = UsedCarListingStatus.ACTIVE;

    @Field(targetType = FieldType.OBJECT_ID)
    private String publishedInspectionId;

    // Customer-to-customer rule: AutoCare never owns customer-listed vehicles
    private boolean workshopOwned = false;

    public String getListingCode() {
        return listingCode;
    }

    public void setListingCode(String listingCode) {
        this.listingCode = listingCode;
    }

    public String getSellerId() {
        return sellerId;
    }

    public void setSellerId(String sellerId) {
        this.sellerId = sellerId;
    }

    public String getSellerName() {
        return sellerName;
    }

    public void setSellerName(String sellerName) {
        this.sellerName = sellerName;
    }

    public String getSellerCity() {
        return sellerCity;
    }

    public void setSellerCity(String sellerCity) {
        this.sellerCity = sellerCity;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    public String getFuelType() {
        return fuelType;
    }

    public void setFuelType(String fuelType) {
        this.fuelType = fuelType;
    }

    public String getTransmission() {
        return transmission;
    }

    public void setTransmission(String transmission) {
        this.transmission = transmission;
    }

    public int getOwnershipCount() {
        return ownershipCount;
    }

    public void setOwnershipCount(int ownershipCount) {
        this.ownershipCount = ownershipCount;
    }

    public BigDecimal getExpectedPrice() {
        return expectedPrice;
    }

    public void setExpectedPrice(BigDecimal expectedPrice) {
        this.expectedPrice = expectedPrice;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getInsuranceDetails() {
        return insuranceDetails;
    }

    public void setInsuranceDetails(String insuranceDetails) {
        this.insuranceDetails = insuranceDetails;
    }

    public String getRegistrationDetails() {
        return registrationDetails;
    }

    public void setRegistrationDetails(String registrationDetails) {
        this.registrationDetails = registrationDetails;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images != null ? images : new ArrayList<>();
    }

    public UsedCarListingStatus getStatus() {
        return status;
    }

    public void setStatus(UsedCarListingStatus status) {
        this.status = status;
    }

    public String getPublishedInspectionId() {
        return publishedInspectionId;
    }

    public void setPublishedInspectionId(String publishedInspectionId) {
        this.publishedInspectionId = publishedInspectionId;
    }

    public boolean isWorkshopOwned() {
        return workshopOwned;
    }

    public void setWorkshopOwned(boolean workshopOwned) {
        this.workshopOwned = false;
    }
}
