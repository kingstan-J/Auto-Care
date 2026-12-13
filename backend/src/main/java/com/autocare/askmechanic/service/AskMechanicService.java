package com.autocare.askmechanic.service;

import com.autocare.askmechanic.dto.AskMechanicDtos;
import com.autocare.askmechanic.model.MechanicQuestion;
import com.autocare.askmechanic.model.QuestionReply;
import com.autocare.askmechanic.model.QuestionStatus;
import com.autocare.askmechanic.repository.MechanicQuestionRepository;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.service.VehicleService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AskMechanicService {

    private final MechanicQuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final VehicleService vehicleService;
    private final NotificationService notificationService;

    public AskMechanicService(
            MechanicQuestionRepository questionRepository,
            UserRepository userRepository,
            VehicleService vehicleService,
            NotificationService notificationService
    ) {
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.vehicleService = vehicleService;
        this.notificationService = notificationService;
    }

    public AskMechanicDtos.QuestionResponse submitQuestion(
            String customerId,
            AskMechanicDtos.CreateQuestionRequest request
    ) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));

        MechanicQuestion question = new MechanicQuestion();
        question.setQuestionNumber("QST-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT));
        question.setCustomerId(customer.getId());
        question.setCustomerName(customer.getFullName());

        if (request.vehicleId() != null && !request.vehicleId().isBlank()) {
            Vehicle v = vehicleService.getOwnedVehicle(request.vehicleId(), customerId);
            question.setVehicleId(v.getId());
            question.setVehicleSummary(v.getManufacturingYear() + " " + v.getBrand() + " " + v.getModel()
                    + " (" + v.getRegistrationNumber() + ")");
        }

        question.setSubject(request.subject().trim());
        question.setQuestionText(request.questionText().trim());
        question.setAttachmentUrls(cleanUrls(request.attachmentUrls()));
        question.setStatus(QuestionStatus.OPEN);
        question.setInspectionNotice(MechanicQuestion.GENERAL_DISCLAIMER);

        return AskMechanicDtos.QuestionResponse.from(questionRepository.save(question));
    }

    public List<AskMechanicDtos.QuestionResponse> listCustomerQuestions(String customerId) {
        return questionRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(AskMechanicDtos.QuestionResponse::from)
                .toList();
    }

    public List<AskMechanicDtos.QuestionResponse> listAllQuestions() {
        return questionRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(AskMechanicDtos.QuestionResponse::from)
                .toList();
    }

    public AskMechanicDtos.QuestionResponse replyToQuestion(
            String questionId,
            String responderId,
            AskMechanicDtos.ReplyQuestionRequest request
    ) {
        MechanicQuestion question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        User responder = userRepository.findById(responderId)
                .orElseThrow(() -> new ResourceNotFoundException("Responder account not found"));

        QuestionReply reply = new QuestionReply();
        reply.setReplyId(UUID.randomUUID().toString().substring(0, 8));
        reply.setResponderId(responder.getId());
        reply.setResponderName(responder.getFullName());
        reply.setResponderRole(responder.getRole().name());
        reply.setReplyText(request.replyText().trim());
        reply.setAttachmentUrls(cleanUrls(request.attachmentUrls()));
        reply.setInspectionRequired(request.inspectionRequired());
        reply.setRepliedAt(Instant.now());

        question.getReplies().add(reply);
        if (request.inspectionRequired()) {
            question.setInspectionRequired(true);
            question.setStatus(QuestionStatus.INSPECTION_RECOMMENDED);
            question.setInspectionNotice(
                    "IN-PERSON INSPECTION REQUIRED: Our technician recommends bringing this vehicle to the AutoCare workshop for a physical inspection before repair."
            );
        } else if (question.getStatus() == QuestionStatus.OPEN) {
            question.setStatus(QuestionStatus.ANSWERED);
        }

        MechanicQuestion saved = questionRepository.save(question);
        notificationService.notify(
                saved.getCustomerId(),
                NotificationType.MECHANIC_REPLY,
                "Mechanic Responded: " + saved.getSubject(),
                responder.getFullName() + " replied to question " + saved.getQuestionNumber()
                        + (request.inspectionRequired() ? " (In-person workshop inspection recommended)." : "."),
                saved.getId() + ":" + reply.getReplyId()
        );
        return AskMechanicDtos.QuestionResponse.from(saved);
    }

    private List<String> cleanUrls(List<String> urls) {
        if (urls == null) return List.of();
        return urls.stream().map(String::trim).filter(u -> !u.isBlank()).limit(4).toList();
    }
}
