package com.autocare.assignment.repository;

import com.autocare.assignment.model.WorkAssignment;
import com.autocare.assignment.model.WorkAssignmentStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface WorkAssignmentRepository extends MongoRepository<WorkAssignment, String> {

    List<WorkAssignment> findAllByJobCardIdOrderByCreatedAtAsc(String jobCardId);

    List<WorkAssignment> findAllByMechanicIdOrderByCreatedAtDesc(String mechanicId);

    List<WorkAssignment> findAllByOrderByCreatedAtDesc();

    long countByMechanicId(String mechanicId);

    long countByMechanicIdAndStatus(String mechanicId, WorkAssignmentStatus status);
}
