package com.autocare.loyalty.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "loyaltyAccounts")
public class LoyaltyAccount extends BaseDocument {

    @Indexed(unique = true)
    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    @Indexed(unique = true)
    private String referralCode;

    @Field(targetType = FieldType.OBJECT_ID)
    private String referredByCustomerId;

    private long totalEarnedPoints;
    private long totalRedeemedPoints;
    private long availablePoints;
    private String tier = "SILVER";

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getReferralCode() {
        return referralCode;
    }

    public void setReferralCode(String referralCode) {
        this.referralCode = referralCode;
    }

    public String getReferredByCustomerId() {
        return referredByCustomerId;
    }

    public void setReferredByCustomerId(String referredByCustomerId) {
        this.referredByCustomerId = referredByCustomerId;
    }

    public long getTotalEarnedPoints() {
        return totalEarnedPoints;
    }

    public void setTotalEarnedPoints(long totalEarnedPoints) {
        this.totalEarnedPoints = totalEarnedPoints;
    }

    public long getTotalRedeemedPoints() {
        return totalRedeemedPoints;
    }

    public void setTotalRedeemedPoints(long totalRedeemedPoints) {
        this.totalRedeemedPoints = totalRedeemedPoints;
    }

    public long getAvailablePoints() {
        return availablePoints;
    }

    public void setAvailablePoints(long availablePoints) {
        this.availablePoints = availablePoints;
    }

    public String getTier() {
        return tier;
    }

    public void setTier(String tier) {
        this.tier = tier;
    }
}
