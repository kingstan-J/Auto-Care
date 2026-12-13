package com.autocare.service.repository;

import com.autocare.service.model.WorkshopService;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface WorkshopServiceRepository extends MongoRepository<WorkshopService, String> {

    List<WorkshopService> findAllByOrderByNameAsc();

    List<WorkshopService> findAllByActiveTrueOrderByNameAsc();

    List<WorkshopService> findAllByDepartmentIdOrderByNameAsc(String departmentId);

    List<WorkshopService> findAllByDepartmentIdAndActiveTrueOrderByNameAsc(String departmentId);

    Optional<WorkshopService> findBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCase(String slug);

    long countByDepartmentId(String departmentId);
}
