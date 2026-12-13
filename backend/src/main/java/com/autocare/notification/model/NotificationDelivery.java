package com.autocare.notification.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "notificationDeliveries")
@CompoundIndex(name = "channel_event_unique", def = "{'channel': 1, 'eventKey': 1}", unique = true)
public class NotificationDelivery extends BaseDocument {

    private String channel;
    private String eventKey;
    private String recipient;
    private String status;
    private String externalMessageId;
    private String errorSummary;

    public NotificationDelivery() {
    }

    public NotificationDelivery(String channel, String eventKey, String recipient, String status) {
        this.channel = channel;
        this.eventKey = eventKey;
        this.recipient = recipient;
        this.status = status;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getEventKey() {
        return eventKey;
    }

    public void setEventKey(String eventKey) {
        this.eventKey = eventKey;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getExternalMessageId() {
        return externalMessageId;
    }

    public void setExternalMessageId(String externalMessageId) {
        this.externalMessageId = externalMessageId;
    }

    public String getErrorSummary() {
        return errorSummary;
    }

    public void setErrorSummary(String errorSummary) {
        this.errorSummary = errorSummary;
    }
}
