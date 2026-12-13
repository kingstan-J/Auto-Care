package com.autocare.ai.damage.repository;

import com.autocare.ai.damage.model.VehicleDamageAssessment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface DamageAssessmentRepository extends MongoRepository<VehicleDamageAssessment, String> {

    List<VehicleDamageAssessment> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);
}
