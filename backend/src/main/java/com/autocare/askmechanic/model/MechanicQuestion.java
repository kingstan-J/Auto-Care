package com.autocare.askmechanic.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.util.ArrayList;
import java.util.List;

@Document(collection = "mechanicQuestions")
public class MechanicQuestion extends BaseDocument {

    public static final String GENERAL_DISCLAIMER =
            "Remote mechanic advice is informational only and never guarantees an accurate diagnosis without a hands-on workshop inspection.";

    @Indexed(unique = true)
    private String questionNumber;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String customerId;

    private String customerName;

    @Field(targetType = FieldType.OBJECT_ID)
    private String vehicleId;

    private String vehicleSummary;
    private String subject;
    private String questionText;
    private List<String> attachmentUrls = new ArrayList<>();

    @Indexed
    private QuestionStatus status = QuestionStatus.OPEN;

    private boolean inspectionRequired = false;
    private String inspectionNotice = GENERAL_DISCLAIMER;
    private List<QuestionReply> replies = new ArrayList<>();

    public String getQuestionNumber() {
        return questionNumber;
    }

    public void setQuestionNumber(String questionNumber) {
        this.questionNumber = questionNumber;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(String vehicleId) {
        this.vehicleId = vehicleId;
    }

    public String getVehicleSummary() {
        return vehicleSummary;
    }

    public void setVehicleSummary(String vehicleSummary) {
        this.vehicleSummary = vehicleSummary;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public List<String> getAttachmentUrls() {
        return attachmentUrls;
    }

    public void setAttachmentUrls(List<String> attachmentUrls) {
        this.attachmentUrls = attachmentUrls;
    }

    public QuestionStatus getStatus() {
        return status;
    }

    public void setStatus(QuestionStatus status) {
        this.status = status;
    }

    public boolean isInspectionRequired() {
        return inspectionRequired;
    }

    public void setInspectionRequired(boolean inspectionRequired) {
        this.inspectionRequired = inspectionRequired;
    }

    public String getInspectionNotice() {
        return inspectionNotice;
    }

    public void setInspectionNotice(String inspectionNotice) {
        this.inspectionNotice = inspectionNotice;
    }

    public List<QuestionReply> getReplies() {
        return replies;
    }

    public void setReplies(List<QuestionReply> replies) {
        this.replies = replies;
    }
}
