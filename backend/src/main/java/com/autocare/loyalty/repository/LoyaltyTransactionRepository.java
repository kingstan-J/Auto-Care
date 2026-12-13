package com.autocare.loyalty.repository;

import com.autocare.loyalty.model.LoyaltyTransaction;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface LoyaltyTransactionRepository extends MongoRepository<LoyaltyTransaction, String> {

    List<LoyaltyTransaction> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);
}
