package com.autocare.payment.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "processedWebhooks")
public class ProcessedWebhookEvent extends BaseDocument {

    @Indexed(unique = true)
    private String eventKey;

    private String provider;
    private String eventType;
    private String outcome;

    public ProcessedWebhookEvent() {
    }

    public ProcessedWebhookEvent(String eventKey, String provider, String eventType, String outcome) {
        this.eventKey = eventKey;
        this.provider = provider;
        this.eventType = eventType;
        this.outcome = outcome;
    }

    public String getEventKey() {
        return eventKey;
    }

    public void setEventKey(String eventKey) {
        this.eventKey = eventKey;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getOutcome() {
        return outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }
}
