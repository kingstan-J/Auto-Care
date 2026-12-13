package com.autocare.notification.service;

import com.autocare.config.AppProperties;
import com.autocare.notification.model.NotificationDelivery;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.repository.NotificationDeliveryRepository;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@Service
public class WhatsappNotificationService {

    private static final Logger log = LoggerFactory.getLogger(WhatsappNotificationService.class);

    private final AppProperties appProperties;
    private final NotificationDeliveryRepository deliveryRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public WhatsappNotificationService(
            AppProperties appProperties,
            NotificationDeliveryRepository deliveryRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.appProperties = appProperties;
        this.deliveryRepository = deliveryRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public boolean sendForNotification(
            String userId,
            NotificationType type,
            String title,
            String message,
            String referenceId
    ) {
        if (!shouldDispatchWhatsapp(type) || userId == null || userId.isBlank()) {
            return false;
        }
        User recipient = userRepository.findById(userId).orElse(null);
        if (recipient == null || recipient.getPhone() == null || recipient.getPhone().isBlank()) {
            return false;
        }
        String sanitizedPhone = sanitizeE164Digits(recipient.getPhone());
        if (sanitizedPhone.length() < 8) {
            return false;
        }

        String ref = (referenceId != null && !referenceId.isBlank())
                ? referenceId
                : String.valueOf(message.hashCode());
        String eventKey = type.name() + ":" + ref;
        String text = "[" + appProperties.getWorkshop().getName() + "] " + title + "\n" + message;
        return dispatchOfficialCloudMessage(sanitizedPhone, eventKey, text);
    }

    public boolean dispatchOfficialCloudMessage(String toDigits, String eventKey, String bodyText) {
        NotificationDelivery delivery = new NotificationDelivery("WHATSAPP", eventKey, toDigits, "PENDING");
        try {
            delivery = deliveryRepository.save(delivery);
        } catch (DuplicateKeyException ex) {
            log.debug("Skipping duplicate WhatsApp message for event {}", eventKey);
            return false;
        }

        AppProperties.Whatsapp wa = appProperties.getWhatsapp();
        if (!wa.isEnabled() || isBlank(wa.getPhoneNumberId()) || isBlank(wa.getAccessToken())) {
            delivery.setStatus("SKIPPED");
            delivery.setErrorSummary("WhatsApp Business API credentials/toggle not configured");
            deliveryRepository.save(delivery);
            return false;
        }

        try {
            String base = wa.getApiBaseUrl().replaceAll("/+$", "");
            String url = base + "/" + wa.getApiVersion() + "/" + wa.getPhoneNumberId().trim() + "/messages";
            String payload = objectMapper.writeValueAsString(Map.of(
                    "messaging_product", "whatsapp",
                    "recipient_type", "individual",
                    "to", toDigits,
                    "type", "text",
                    "text", Map.of(
                            "preview_url", false,
                            "body", bodyText
                    )
            ));

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(12))
                    .header("Authorization", "Bearer " + wa.getAccessToken().trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                delivery.setStatus("FAILED");
                delivery.setErrorSummary("HTTP " + resp.statusCode() + ": " + truncate(resp.body(), 240));
                deliveryRepository.save(delivery);
                return false;
            }

            JsonNode root = objectMapper.readTree(resp.body());
            JsonNode messages = root.get("messages");
            if (messages == null || !messages.isArray() || messages.isEmpty() || messages.get(0).get("id") == null) {
                delivery.setStatus("FAILED");
                delivery.setErrorSummary("Unexpected WhatsApp API response format");
                deliveryRepository.save(delivery);
                return false;
            }

            delivery.setStatus("SENT");
            delivery.setExternalMessageId(messages.get(0).get("id").asText());
            delivery.setErrorSummary(null);
            deliveryRepository.save(delivery);
            return true;
        } catch (Exception ex) {
            delivery.setStatus("FAILED");
            delivery.setErrorSummary(truncate(ex.getMessage(), 240));
            deliveryRepository.save(delivery);
            log.warn("WhatsApp Cloud API call failed for {}: {}", eventKey, ex.getMessage());
            return false;
        }
    }

    private boolean shouldDispatchWhatsapp(NotificationType type) {
        return switch (type) {
            case BOOKING_CONFIRMATION,
                    APPOINTMENT_REMINDER,
                    VEHICLE_RECEIVED,
                    REPAIR_PROGRESS,
                    RECOMMENDATION_ADDED,
                    VEHICLE_READY,
                    ORDER_CONFIRMED,
                    ORDER_STATUS_UPDATED,
                    ORDER_REFUNDED,
                    LISTING_ENQUIRY,
                    ROADSIDE_REQUESTED,
                    ROADSIDE_UPDATED -> true;
            default -> false;
        };
    }

    private String sanitizeE164Digits(String raw) {
        return raw.replaceAll("[^0-9]", "");
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }

    private String truncate(String val, int max) {
        if (val == null) return "";
        return val.length() <= max ? val : val.substring(0, max);
    }
}
