package com.autocare.loyalty.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "loyaltyTransactions")
@CompoundIndex(name = "loyalty_customer_event_unique", def = "{'customerId': 1, 'eventKey': 1}", unique = true)
public class LoyaltyTransaction extends BaseDocument {

    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    private String eventKey;
    private String sourceType;
    private long pointsDelta;
    private String description;

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getEventKey() {
        return eventKey;
    }

    public void setEventKey(String eventKey) {
        this.eventKey = eventKey;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public long getPointsDelta() {
        return pointsDelta;
    }

    public void setPointsDelta(long pointsDelta) {
        this.pointsDelta = pointsDelta;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
