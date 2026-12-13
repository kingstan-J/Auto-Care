package com.autocare.product.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "products")
public class Product extends BaseDocument {

    @Indexed(unique = true)
    private String sku;

    private String name;

    @Indexed
    private ProductCategory category;

    private String brand = "AutoCare Workshop OEM";
    private String summary;
    private String description;
    private BigDecimal price = BigDecimal.ZERO;
    private int stockQuantity = 0;
    private boolean active = true;
    private String imageUrl;
    private List<String> images = new ArrayList<>();
    private Map<String, String> specs = new LinkedHashMap<>();
    private boolean universalFit = false;
    private List<VehicleFitment> compatibleVehicles = new ArrayList<>();

    // Business rule: only AutoCare's workshop is allowed to sell spare parts
    private boolean soldByWorkshop = true;

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public void setCategory(ProductCategory category) {
        this.category = category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public List<String> getImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images != null ? images : new ArrayList<>();
    }

    public Map<String, String> getSpecs() {
        return specs;
    }

    public void setSpecs(Map<String, String> specs) {
        this.specs = specs != null ? specs : new LinkedHashMap<>();
    }

    public boolean isUniversalFit() {
        return universalFit;
    }

    public void setUniversalFit(boolean universalFit) {
        this.universalFit = universalFit;
    }

    public List<VehicleFitment> getCompatibleVehicles() {
        return compatibleVehicles;
    }

    public void setCompatibleVehicles(List<VehicleFitment> compatibleVehicles) {
        this.compatibleVehicles = compatibleVehicles != null ? compatibleVehicles : new ArrayList<>();
    }

    public boolean isSoldByWorkshop() {
        return soldByWorkshop;
    }

    public void setSoldByWorkshop(boolean soldByWorkshop) {
        this.soldByWorkshop = true;
    }
}
