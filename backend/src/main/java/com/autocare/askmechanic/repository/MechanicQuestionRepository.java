package com.autocare.askmechanic.repository;

import com.autocare.askmechanic.model.MechanicQuestion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MechanicQuestionRepository extends MongoRepository<MechanicQuestion, String> {

    List<MechanicQuestion> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);

    List<MechanicQuestion> findAllByOrderByCreatedAtDesc();
}
