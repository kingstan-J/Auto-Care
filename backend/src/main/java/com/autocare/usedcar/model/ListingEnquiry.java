package com.autocare.usedcar.model;

import com.autocare.common.model.BaseDocument;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "listingEnquiries")
public class ListingEnquiry extends BaseDocument {

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String listingId;

    private String listingCode;
    private String listingTitle;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String sellerId;

    @Indexed
    @Field(targetType = FieldType.OBJECT_ID)
    private String buyerId;

    private String buyerName;
    private EnquiryType type = EnquiryType.GENERAL_ENQUIRY;
    private String message;
    private LocalDate preferredTestDriveDate;
    private String preferredContactNote;
    private String sellerReply;
    private Instant repliedAt;
    private EnquiryStatus status = EnquiryStatus.OPEN;

    public String getListingId() {
        return listingId;
    }

    public void setListingId(String listingId) {
        this.listingId = listingId;
    }

    public String getListingCode() {
        return listingCode;
    }

    public void setListingCode(String listingCode) {
        this.listingCode = listingCode;
    }

    public String getListingTitle() {
        return listingTitle;
    }

    public void setListingTitle(String listingTitle) {
        this.listingTitle = listingTitle;
    }

    public String getSellerId() {
        return sellerId;
    }

    public void setSellerId(String sellerId) {
        this.sellerId = sellerId;
    }

    public String getBuyerId() {
        return buyerId;
    }

    public void setBuyerId(String buyerId) {
        this.buyerId = buyerId;
    }

    public String getBuyerName() {
        return buyerName;
    }

    public void setBuyerName(String buyerName) {
        this.buyerName = buyerName;
    }

    public EnquiryType getType() {
        return type;
    }

    public void setType(EnquiryType type) {
        this.type = type;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDate getPreferredTestDriveDate() {
        return preferredTestDriveDate;
    }

    public void setPreferredTestDriveDate(LocalDate preferredTestDriveDate) {
        this.preferredTestDriveDate = preferredTestDriveDate;
    }

    public String getPreferredContactNote() {
        return preferredContactNote;
    }

    public void setPreferredContactNote(String preferredContactNote) {
        this.preferredContactNote = preferredContactNote;
    }

    public String getSellerReply() {
        return sellerReply;
    }

    public void setSellerReply(String sellerReply) {
        this.sellerReply = sellerReply;
    }

    public Instant getRepliedAt() {
        return repliedAt;
    }

    public void setRepliedAt(Instant repliedAt) {
        this.repliedAt = repliedAt;
    }

    public EnquiryStatus getStatus() {
        return status;
    }

    public void setStatus(EnquiryStatus status) {
        this.status = status;
    }
}
