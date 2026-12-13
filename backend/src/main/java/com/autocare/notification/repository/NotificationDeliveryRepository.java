package com.autocare.notification.repository;

import com.autocare.notification.model.NotificationDelivery;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface NotificationDeliveryRepository extends MongoRepository<NotificationDelivery, String> {

    Optional<NotificationDelivery> findByChannelAndEventKey(String channel, String eventKey);
}
