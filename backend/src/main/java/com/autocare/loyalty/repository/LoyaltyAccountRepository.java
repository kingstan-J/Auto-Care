package com.autocare.loyalty.repository;

import com.autocare.loyalty.model.LoyaltyAccount;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface LoyaltyAccountRepository extends MongoRepository<LoyaltyAccount, String> {

    Optional<LoyaltyAccount> findByCustomerId(String customerId);

    Optional<LoyaltyAccount> findByReferralCodeIgnoreCase(String referralCode);
}
