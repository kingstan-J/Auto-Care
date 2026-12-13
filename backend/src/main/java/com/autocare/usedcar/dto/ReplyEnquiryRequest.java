package com.autocare.usedcar.dto;

import com.autocare.usedcar.model.EnquiryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReplyEnquiryRequest(
        @NotBlank(message = "Reply message is required")
        @Size(max = 1000, message = "Reply cannot exceed 1000 characters")
        String sellerReply,

        EnquiryStatus status
) {
}
