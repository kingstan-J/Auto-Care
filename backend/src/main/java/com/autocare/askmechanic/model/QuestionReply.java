package com.autocare.askmechanic.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class QuestionReply {

    private String replyId;
    private String responderId;
    private String responderName;
    private String responderRole;
    private String replyText;
    private List<String> attachmentUrls = new ArrayList<>();
    private boolean inspectionRequired;
    private Instant repliedAt = Instant.now();

    public String getReplyId() {
        return replyId;
    }

    public void setReplyId(String replyId) {
        this.replyId = replyId;
    }

    public String getResponderId() {
        return responderId;
    }

    public void setResponderId(String responderId) {
        this.responderId = responderId;
    }

    public String getResponderName() {
        return responderName;
    }

    public void setResponderName(String responderName) {
        this.responderName = responderName;
    }

    public String getResponderRole() {
        return responderRole;
    }

    public void setResponderRole(String responderRole) {
        this.responderRole = responderRole;
    }

    public String getReplyText() {
        return replyText;
    }

    public void setReplyText(String replyText) {
        this.replyText = replyText;
    }

    public List<String> getAttachmentUrls() {
        return attachmentUrls;
    }

    public void setAttachmentUrls(List<String> attachmentUrls) {
        this.attachmentUrls = attachmentUrls;
    }

    public boolean isInspectionRequired() {
        return inspectionRequired;
    }

    public void setInspectionRequired(boolean inspectionRequired) {
        this.inspectionRequired = inspectionRequired;
    }

    public Instant getRepliedAt() {
        return repliedAt;
    }

    public void setRepliedAt(Instant repliedAt) {
        this.repliedAt = repliedAt;
    }
}
