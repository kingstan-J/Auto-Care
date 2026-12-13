package com.autocare.loyalty.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "rewardRedemptions")
public class RewardRedemption extends BaseDocument {

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    private String rewardCode;
    private String rewardTitle;
    private long pointsSpent;

    @Indexed(unique = true)
    private String voucherCode;

    private String status = "ACTIVE";

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getRewardCode() {
        return rewardCode;
    }

    public void setRewardCode(String rewardCode) {
        this.rewardCode = rewardCode;
    }

    public String getRewardTitle() {
        return rewardTitle;
    }

    public void setRewardTitle(String rewardTitle) {
        this.rewardTitle = rewardTitle;
    }

    public long getPointsSpent() {
        return pointsSpent;
    }

    public void setPointsSpent(long pointsSpent) {
        this.pointsSpent = pointsSpent;
    }

    public String getVoucherCode() {
        return voucherCode;
    }

    public void setVoucherCode(String voucherCode) {
        this.voucherCode = voucherCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
