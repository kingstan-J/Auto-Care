package com.autocare.notification.service;

import com.autocare.config.AppProperties;
import com.autocare.notification.model.NotificationDelivery;
import com.autocare.notification.repository.NotificationDeliveryRepository;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final AppProperties appProperties;
    private final NotificationDeliveryRepository deliveryRepository;
    private final UserRepository userRepository;

    public EmailNotificationService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            AppProperties appProperties,
            NotificationDeliveryRepository deliveryRepository,
            UserRepository userRepository
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.appProperties = appProperties;
        this.deliveryRepository = deliveryRepository;
        this.userRepository = userRepository;
    }

    public void sendRegistrationConfirmation(User user) {
        if (user == null || isBlank(user.getEmail())) return;
        String eventKey = "REGISTRATION:" + user.getId();
        String subject = "Welcome to " + appProperties.getWorkshop().getName();
        String body = "Hello " + user.getFullName() + ",\n\n"
                + "Your AutoCare customer account has been successfully registered.\n"
                + "You can now book workshop services, order genuine workshop spare parts, and manage your vehicles online.\n\n"
                + "Thank you,\n" + appProperties.getWorkshop().getName();
        sendDeduplicated(user.getEmail(), eventKey, subject, body);
    }

    public void sendPasswordReset(User user, String rawToken, String requestId) {
        if (user == null || isBlank(user.getEmail())) return;
        String eventKey = "PASSWORD_RESET:" + requestId;
        String resetLink = appProperties.getMail().getResetUrlBase() + "?resetToken=" + rawToken;
        String subject = appProperties.getWorkshop().getName() + " — Password Reset Request";
        String body = "Hello " + user.getFullName() + ",\n\n"
                + "A password reset was requested for your AutoCare account. This token expires in 15 minutes:\n"
                + resetLink + "\n\nToken: " + rawToken + "\n\n"
                + "If you did not request this, you can safely ignore this message.";
        sendDeduplicated(user.getEmail(), eventKey, subject, body);
    }

    public void sendBookingConfirmation(String userId, String referenceId, String title, String message) {
        sendUserNotificationEmail(userId, "BOOKING:" + safeRef(referenceId), title, message);
    }

    public void sendInvoiceIssued(String userId, String referenceId, String title, String message) {
        sendUserNotificationEmail(userId, "INVOICE:" + safeRef(referenceId), title, message);
    }

    public void sendOrderConfirmation(String userId, String referenceId, String title, String message) {
        sendUserNotificationEmail(userId, "ORDER:" + safeRef(referenceId), title, message);
    }

    public void sendDirectOrderEmail(User user, String orderNumber, BigDecimal totalAmount, String orderId) {
        if (user == null || isBlank(user.getEmail())) return;
        sendDeduplicated(
                user.getEmail(),
                "ORDER:" + orderId,
                "Order Confirmation " + orderNumber,
                "Hello " + user.getFullName() + ", your order " + orderNumber
                        + " (₹" + totalAmount + ") has been confirmed by "
                        + appProperties.getWorkshop().getName() + "."
        );
    }

    private void sendUserNotificationEmail(String userId, String eventKey, String subject, String message) {
        if (isBlank(userId)) return;
        userRepository.findById(userId).ifPresent(user -> {
            if (!isBlank(user.getEmail())) {
                String body = "Hello " + user.getFullName() + ",\n\n" + message + "\n\n"
                        + appProperties.getWorkshop().getName()
                        + " | " + appProperties.getWorkshop().getPhone();
                sendDeduplicated(user.getEmail(), eventKey, subject, body);
            }
        });
    }

    public boolean sendDeduplicated(String toEmail, String eventKey, String subject, String textBody) {
        NotificationDelivery delivery = new NotificationDelivery("EMAIL", eventKey, toEmail, "PENDING");
        try {
            delivery = deliveryRepository.save(delivery);
        } catch (DuplicateKeyException ex) {
            log.debug("Skipping duplicate email notification for key {}", eventKey);
            return false;
        }

        if (!appProperties.getMail().isEnabled()) {
            delivery.setStatus("SKIPPED");
            delivery.setErrorSummary("MAIL_ENABLED is false");
            deliveryRepository.save(delivery);
            return false;
        }

        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            delivery.setStatus("SKIPPED");
            delivery.setErrorSummary("JavaMailSender bean unavailable");
            deliveryRepository.save(delivery);
            return false;
        }

        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(appProperties.getMail().getFrom());
            msg.setTo(toEmail.trim());
            msg.setSubject(subject);
            msg.setText(textBody);
            sender.send(msg);
            delivery.setStatus("SENT");
            delivery.setErrorSummary(null);
            deliveryRepository.save(delivery);
            return true;
        } catch (Exception ex) {
            delivery.setStatus("FAILED");
            delivery.setErrorSummary(ex.getMessage());
            deliveryRepository.save(delivery);
            log.warn("Email send failed for {} ({}): {}", toEmail, eventKey, ex.getMessage());
            return false;
        }
    }

    private String safeRef(String ref) {
        return ref != null && !ref.isBlank() ? ref : String.valueOf(System.nanoTime());
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }
}
