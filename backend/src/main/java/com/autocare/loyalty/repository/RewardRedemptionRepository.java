package com.autocare.loyalty.repository;

import com.autocare.loyalty.model.RewardRedemption;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface RewardRedemptionRepository extends MongoRepository<RewardRedemption, String> {

    List<RewardRedemption> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);
}
