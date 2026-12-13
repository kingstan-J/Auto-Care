package com.autocare.jobcard.service;

import com.autocare.assignment.model.PartUsage;
import com.autocare.assignment.model.WorkAssignment;
import com.autocare.assignment.model.WorkAssignmentStatus;
import com.autocare.assignment.repository.WorkAssignmentRepository;
import com.autocare.booking.model.BookingStatus;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.jobcard.model.AdditionalRecommendation;
import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class WorkshopProgressService {

    private final JobCardRepository jobCardRepository;
    private final BookingRepository bookingRepository;
    private final WorkAssignmentRepository assignmentRepository;
    private final NotificationService notificationService;

    public WorkshopProgressService(
            JobCardRepository jobCardRepository,
            BookingRepository bookingRepository,
            WorkAssignmentRepository assignmentRepository,
            NotificationService notificationService
    ) {
        this.jobCardRepository = jobCardRepository;
        this.bookingRepository = bookingRepository;
        this.assignmentRepository = assignmentRepository;
        this.notificationService = notificationService;
    }

    public JobCard syncJobCardProgress(String jobCardId) {
        JobCard jobCard = jobCardRepository.findById(jobCardId).orElse(null);
        if (jobCard == null) {
            return null;
        }

        List<WorkAssignment> assignments = assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(jobCardId);

        BigDecimal partsTotal = BigDecimal.ZERO;
        for (WorkAssignment task : assignments) {
            for (PartUsage part : task.getPartsUsed()) {
                BigDecimal lineCost = part.getUnitCost().multiply(BigDecimal.valueOf(part.getQuantity()));
                partsTotal = partsTotal.add(lineCost);
            }
        }
        for (AdditionalRecommendation rec : jobCard.getAdditionalRecommendations()) {
            if (rec.isApproved() && rec.getEstimatedCost() != null) {
                partsTotal = partsTotal.add(rec.getEstimatedCost());
            }
        }
        jobCard.setAdditionalPartsCost(partsTotal);
        jobCard.setTotalEstimatedCost(jobCard.getEstimatedServiceCost().add(partsTotal));

        if (jobCard.getStatus() != JobCardStatus.COMPLETED) {
            JobCardStatus previousStatus = jobCard.getStatus();
            JobCardStatus nextCardStatus = computeJobCardStatus(assignments);
            jobCard.setStatus(nextCardStatus);

            if (jobCard.getBookingId() != null) {
                bookingRepository.findById(jobCard.getBookingId()).ifPresent(booking -> {
                    if (booking.getStatus() != BookingStatus.COMPLETED && booking.getStatus() != BookingStatus.CANCELLED) {
                        booking.setStatus(mapBookingStatus(nextCardStatus));
                        bookingRepository.save(booking);
                    }
                });
            }

            if (nextCardStatus == JobCardStatus.READY_FOR_DELIVERY
                    && previousStatus != JobCardStatus.READY_FOR_DELIVERY) {
                notificationService.notify(
                        jobCard.getCustomerId(),
                        NotificationType.VEHICLE_READY,
                        "Vehicle Ready for Delivery",
                        "All scheduled tasks on " + jobCard.getJobCardNumber() + " for your "
                                + jobCard.getVehicleYear() + " " + jobCard.getVehicleBrand() + " "
                                + jobCard.getVehicleModel() + " are complete and ready for workshop pickup.",
                        jobCard.getId()
                );
            }
        }

        return jobCardRepository.save(jobCard);
    }

    private JobCardStatus computeJobCardStatus(List<WorkAssignment> assignments) {
        if (assignments.isEmpty()) {
            return JobCardStatus.OPEN;
        }

        boolean allCompleted = assignments.stream()
                .allMatch(a -> a.getStatus() == WorkAssignmentStatus.COMPLETED);
        if (allCompleted) {
            return JobCardStatus.READY_FOR_DELIVERY;
        }

        boolean anyInProgress = assignments.stream()
                .anyMatch(a -> a.getStatus() == WorkAssignmentStatus.IN_PROGRESS);
        boolean anyOnHold = assignments.stream()
                .anyMatch(a -> a.getStatus() == WorkAssignmentStatus.ON_HOLD);
        if (anyOnHold && !anyInProgress) {
            return JobCardStatus.ON_HOLD;
        }

        boolean anyStartedOrAssigned = assignments.stream()
                .anyMatch(a -> a.getStatus() == WorkAssignmentStatus.IN_PROGRESS
                        || a.getStatus() == WorkAssignmentStatus.ACCEPTED
                        || a.getStatus() == WorkAssignmentStatus.ASSIGNED
                        || a.getStatus() == WorkAssignmentStatus.COMPLETED);
        if (anyStartedOrAssigned) {
            return JobCardStatus.IN_PROGRESS;
        }

        return JobCardStatus.OPEN;
    }

    private BookingStatus mapBookingStatus(JobCardStatus status) {
        return switch (status) {
            case OPEN -> BookingStatus.VEHICLE_RECEIVED;
            case IN_PROGRESS, ON_HOLD -> BookingStatus.IN_PROGRESS;
            case READY_FOR_DELIVERY -> BookingStatus.READY_FOR_DELIVERY;
            case COMPLETED -> BookingStatus.COMPLETED;
        };
    }
}
