package com.autocare.maintenance.repository;

import com.autocare.maintenance.model.MaintenanceReminder;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MaintenanceReminderRepository extends MongoRepository<MaintenanceReminder, String> {

    List<MaintenanceReminder> findAllByCustomerIdOrderByNextDueDateAsc(String customerId);

    List<MaintenanceReminder> findAllByCustomerIdAndVehicleIdOrderByNextDueDateAsc(String customerId, String vehicleId);

    Optional<MaintenanceReminder> findByIdAndCustomerId(String id, String customerId);
}
