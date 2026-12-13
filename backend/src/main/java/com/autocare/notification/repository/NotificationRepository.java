package com.autocare.notification.repository;

import com.autocare.notification.model.Notification;
import com.autocare.notification.model.NotificationType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    List<Notification> findAllByUserIdOrderByCreatedAtDesc(String userId);

    long countByUserIdAndReadFalse(String userId);

    boolean existsByUserIdAndTypeAndReferenceId(String userId, NotificationType type, String referenceId);
}
