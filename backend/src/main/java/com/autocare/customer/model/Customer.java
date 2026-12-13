package com.autocare.customer.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.util.ArrayList;
import java.util.List;

@Document(collection = "customers")
public class Customer extends BaseDocument {

    @Indexed(unique = true)
    @Field(targetType = FieldType.OBJECT_ID)
    private String userId;

    private String address;
    private String city;
    private String preferredContactMethod = "EMAIL";
    private String emergencyContact;
    private String notes;
    private List<String> wishlistProductIds = new ArrayList<>();
    private List<String> favouriteListingIds = new ArrayList<>();

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPreferredContactMethod() {
        return preferredContactMethod;
    }

    public void setPreferredContactMethod(String preferredContactMethod) {
        this.preferredContactMethod = preferredContactMethod;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    public List<String> getWishlistProductIds() {
        return wishlistProductIds;
    }

    public void setWishlistProductIds(List<String> wishlistProductIds) {
        this.wishlistProductIds = wishlistProductIds != null ? wishlistProductIds : new ArrayList<>();
    }

    public List<String> getFavouriteListingIds() {
        return favouriteListingIds;
    }

    public void setFavouriteListingIds(List<String> favouriteListingIds) {
        this.favouriteListingIds = favouriteListingIds != null ? favouriteListingIds : new ArrayList<>();
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
