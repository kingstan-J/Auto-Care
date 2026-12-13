package com.autocare.auth.repository;

import com.autocare.auth.model.RevokedToken;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RevokedTokenRepository extends MongoRepository<RevokedToken, String> {

    boolean existsByJti(String jti);
}
