package com.autocare.jobcard.repository;

import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface JobCardRepository extends MongoRepository<JobCard, String> {

    Optional<JobCard> findByBookingId(String bookingId);

    List<JobCard> findAllByOrderByCreatedAtDesc();

    List<JobCard> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);

    List<JobCard> findAllByVehicleIdOrderByCreatedAtDesc(String vehicleId);

    long countByStatusIn(Collection<JobCardStatus> statuses);

    long countByStatus(JobCardStatus status);

    long countByCustomerIdAndStatus(String customerId, JobCardStatus status);
}
