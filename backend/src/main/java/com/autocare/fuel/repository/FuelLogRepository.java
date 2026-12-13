package com.autocare.fuel.repository;

import com.autocare.fuel.model.FuelLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface FuelLogRepository extends MongoRepository<FuelLog, String> {

    List<FuelLog> findAllByCustomerIdOrderByFuelDateDescCreatedAtDesc(String customerId);

    List<FuelLog> findAllByCustomerIdAndVehicleIdOrderByFuelDateDescCreatedAtDesc(String customerId, String vehicleId);

    Optional<FuelLog> findByIdAndCustomerId(String id, String customerId);
}
