package com.autocare.askmechanic.dto;

import com.autocare.askmechanic.model.MechanicQuestion;
import com.autocare.askmechanic.model.QuestionReply;
import com.autocare.askmechanic.model.QuestionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record AskMechanicDtos() {

    public record CreateQuestionRequest(
            String vehicleId,

            @NotBlank(message = "Question subject is required")
            @Size(min = 4, max = 140)
            String subject,

            @NotBlank(message = "Please describe your vehicle question")
            @Size(min = 10, max = 2500)
            String questionText,

            List<String> attachmentUrls
    ) {
    }

    public record ReplyQuestionRequest(
            @NotBlank(message = "Reply text is required")
            @Size(min = 5, max = 2500)
            String replyText,

            List<String> attachmentUrls,

            boolean inspectionRequired
    ) {
    }

    public record QuestionResponse(
            String id,
            String questionNumber,
            String customerId,
            String customerName,
            String vehicleId,
            String vehicleSummary,
            String subject,
            String questionText,
            List<String> attachmentUrls,
            QuestionStatus status,
            boolean inspectionRequired,
            String inspectionNotice,
            List<QuestionReply> replies,
            Instant createdAt
    ) {
        public static QuestionResponse from(MechanicQuestion q) {
            return new QuestionResponse(
                    q.getId(),
                    q.getQuestionNumber(),
                    q.getCustomerId(),
                    q.getCustomerName(),
                    q.getVehicleId(),
                    q.getVehicleSummary(),
                    q.getSubject(),
                    q.getQuestionText(),
                    q.getAttachmentUrls(),
                    q.getStatus(),
                    q.isInspectionRequired(),
                    q.getInspectionNotice(),
                    q.getReplies(),
                    q.getCreatedAt()
            );
        }
    }
}
