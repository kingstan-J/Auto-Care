package com.autocare.mechanic.repository;

import com.autocare.mechanic.model.MechanicProfile;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface MechanicProfileRepository extends MongoRepository<MechanicProfile, String> {

    Optional<MechanicProfile> findByUserId(String userId);

    Optional<MechanicProfile> findByEmployeeCodeIgnoreCase(String employeeCode);

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    long countByAvailableTrue();
}
