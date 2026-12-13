package com.autocare.vehicle.repository;

import com.autocare.vehicle.model.Vehicle;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends MongoRepository<Vehicle, String> {

    List<Vehicle> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);

    Optional<Vehicle> findByRegistrationNumberIgnoreCase(String registrationNumber);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    long countByCustomerId(String customerId);
}
