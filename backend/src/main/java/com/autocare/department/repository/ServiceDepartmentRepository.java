package com.autocare.department.repository;

import com.autocare.department.model.ServiceDepartment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ServiceDepartmentRepository extends MongoRepository<ServiceDepartment, String> {

    List<ServiceDepartment> findAllByOrderByDisplayOrderAscNameAsc();

    List<ServiceDepartment> findAllByActiveTrueOrderByDisplayOrderAscNameAsc();

    Optional<ServiceDepartment> findBySlugIgnoreCase(String slug);

    boolean existsByNameIgnoreCase(String name);

    boolean existsBySlugIgnoreCase(String slug);
}
