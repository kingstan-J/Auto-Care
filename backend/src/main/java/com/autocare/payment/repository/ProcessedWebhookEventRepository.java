package com.autocare.payment.repository;

import com.autocare.payment.model.ProcessedWebhookEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ProcessedWebhookEventRepository extends MongoRepository<ProcessedWebhookEvent, String> {

    boolean existsByEventKey(String eventKey);
}
