package com.autocare.inspection.repository;

import com.autocare.inspection.model.VehicleInspection;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleInspectionRepository extends MongoRepository<VehicleInspection, String> {

    List<VehicleInspection> findAllByOrderByCreatedAtDesc();

    List<VehicleInspection> findAllByRequesterIdOrderByCreatedAtDesc(String requesterId);

    List<VehicleInspection> findAllByAssignedMechanicIdOrderByCreatedAtDesc(String mechanicId);

    Optional<VehicleInspection> findFirstByListingIdOrderByCreatedAtDesc(String listingId);
}
