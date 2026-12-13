package com.autocare.vault.repository;

import com.autocare.vault.model.VehicleDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleDocumentRepository extends MongoRepository<VehicleDocument, String> {

    List<VehicleDocument> findAllByCustomerIdOrderByExpiryDateAscCreatedAtDesc(String customerId);

    Optional<VehicleDocument> findByIdAndCustomerId(String id, String customerId);
}
