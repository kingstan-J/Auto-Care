package com.autocare.notification.service;

import com.autocare.booking.model.Booking;
import com.autocare.booking.model.BookingStatus;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.notification.dto.NotificationResponse;
import com.autocare.notification.model.Notification;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final BookingRepository bookingRepository;
    private final WhatsappNotificationService whatsappNotificationService;
    private final EmailNotificationService emailNotificationService;

    public NotificationService(
            NotificationRepository notificationRepository,
            BookingRepository bookingRepository,
            WhatsappNotificationService whatsappNotificationService,
            EmailNotificationService emailNotificationService
    ) {
        this.notificationRepository = notificationRepository;
        this.bookingRepository = bookingRepository;
        this.whatsappNotificationService = whatsappNotificationService;
        this.emailNotificationService = emailNotificationService;
    }

    public NotificationResponse notify(
            String userId,
            NotificationType type,
            String title,
            String message,
            String referenceId
    ) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setReferenceId(referenceId);
        notification.setRead(false);
        Notification saved = notificationRepository.save(notification);

        whatsappNotificationService.sendForNotification(userId, type, title, message, referenceId);

        if (type == NotificationType.BOOKING_CONFIRMATION) {
            emailNotificationService.sendBookingConfirmation(userId, referenceId, title, message);
        } else if (type == NotificationType.INVOICE_ISSUED) {
            emailNotificationService.sendInvoiceIssued(userId, referenceId, title, message);
        } else if (type == NotificationType.ORDER_CONFIRMED) {
            emailNotificationService.sendOrderConfirmation(userId, referenceId, title, message);
        }

        return NotificationResponse.from(saved);
    }

    public List<NotificationResponse> listForUser(String userId) {
        generateUpcomingAppointmentReminders(userId);
        return notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    public long countUnread(String userId) {
        generateUpcomingAppointmentReminders(userId);
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    public NotificationResponse markRead(String notificationId, String userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!n.getUserId().equals(userId)) {
            throw new BusinessException("You cannot modify another user's notification", HttpStatus.FORBIDDEN);
        }
        n.setRead(true);
        return NotificationResponse.from(notificationRepository.save(n));
    }

    public void markAllRead(String userId) {
        List<Notification> list = notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        list.stream()
                .filter(n -> !n.isRead())
                .forEach(n -> {
                    n.setRead(true);
                    notificationRepository.save(n);
                });
    }

    private void generateUpcomingAppointmentReminders(String userId) {
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        List<Booking> bookings = bookingRepository.findAllByCustomerIdOrderByScheduledDateDescCreatedAtDesc(userId);
        for (Booking b : bookings) {
            if ((b.getStatus() == BookingStatus.CONFIRMED || b.getStatus() == BookingStatus.PENDING)
                    && (b.getScheduledDate().equals(today) || b.getScheduledDate().equals(tomorrow))) {
                boolean alreadySent = notificationRepository.existsByUserIdAndTypeAndReferenceId(
                        userId,
                        NotificationType.APPOINTMENT_REMINDER,
                        b.getId()
                );
                if (!alreadySent) {
                    notify(
                            userId,
                            NotificationType.APPOINTMENT_REMINDER,
                            "Upcoming Service Appointment Reminder",
                            "Reminder: Your appointment " + b.getBookingNumber() + " for "
                                    + b.getVehicleSummary() + " is scheduled for "
                                    + b.getScheduledDate() + " at " + b.getTimeSlot() + ".",
                            b.getId()
                    );
                }
            }
        }
    }
}
