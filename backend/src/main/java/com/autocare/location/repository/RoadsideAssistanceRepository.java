package com.autocare.location.repository;

import com.autocare.location.model.RoadsideAssistanceRequest;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface RoadsideAssistanceRepository extends MongoRepository<RoadsideAssistanceRequest, String> {

    List<RoadsideAssistanceRequest> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);

    List<RoadsideAssistanceRequest> findAllByOrderByCreatedAtDesc();

    Optional<RoadsideAssistanceRequest> findByIdAndCustomerId(String id, String customerId);
}
