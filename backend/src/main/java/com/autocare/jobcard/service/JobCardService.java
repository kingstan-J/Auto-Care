package com.autocare.jobcard.service;

import com.autocare.assignment.dto.WorkAssignmentResponse;
import com.autocare.assignment.model.PartUsage;
import com.autocare.assignment.model.WorkAssignment;
import com.autocare.assignment.model.WorkAssignmentStatus;
import com.autocare.assignment.repository.WorkAssignmentRepository;
import com.autocare.booking.model.BookedServiceItem;
import com.autocare.booking.model.Booking;
import com.autocare.booking.model.BookingStatus;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.invoice.model.Invoice;
import com.autocare.invoice.model.InvoicePaymentStatus;
import com.autocare.invoice.repository.InvoiceRepository;
import com.autocare.jobcard.dto.CreateJobCardRequest;
import com.autocare.jobcard.dto.CustomerJobCardResponse;
import com.autocare.jobcard.dto.CustomerTaskProgressResponse;
import com.autocare.jobcard.dto.JobCardResponse;
import com.autocare.jobcard.dto.RecommendationRequest;
import com.autocare.jobcard.dto.UpdateJobCardRequest;
import com.autocare.jobcard.model.AdditionalRecommendation;
import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.autocare.vehicle.dto.VehicleServiceHistoryResponse;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.repository.VehicleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class JobCardService {

    private final JobCardRepository jobCardRepository;
    private final BookingRepository bookingRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final WorkAssignmentRepository assignmentRepository;
    private final InvoiceRepository invoiceRepository;
    private final WorkshopProgressService progressService;
    private final NotificationService notificationService;

    public JobCardService(
            JobCardRepository jobCardRepository,
            BookingRepository bookingRepository,
            VehicleRepository vehicleRepository,
            UserRepository userRepository,
            WorkAssignmentRepository assignmentRepository,
            InvoiceRepository invoiceRepository,
            WorkshopProgressService progressService,
            NotificationService notificationService
    ) {
        this.jobCardRepository = jobCardRepository;
        this.bookingRepository = bookingRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.invoiceRepository = invoiceRepository;
        this.progressService = progressService;
        this.notificationService = notificationService;
    }

    public JobCardResponse createFromBooking(String bookingId, CreateJobCardRequest request) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessException("Cannot create a job card for a cancelled or completed booking", HttpStatus.BAD_REQUEST);
        }
        if (booking.getJobCardId() != null || jobCardRepository.findByBookingId(bookingId).isPresent()) {
            throw new BusinessException("A job card already exists for this booking", HttpStatus.CONFLICT);
        }

        User customer = userRepository.findById(booking.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));
        Vehicle vehicle = vehicleRepository.findById(booking.getVehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));

        JobCard card = new JobCard();
        card.setJobCardNumber(generateJobCardNumber());
        card.setBookingId(booking.getId());
        card.setCustomerId(customer.getId());
        card.setCustomerName(customer.getFullName());
        card.setCustomerEmail(customer.getEmail());
        card.setCustomerPhone(customer.getPhone());
        card.setVehicleId(vehicle.getId());
        card.setVehicleBrand(vehicle.getBrand());
        card.setVehicleModel(vehicle.getModel());
        card.setVehicleYear(vehicle.getManufacturingYear());
        card.setRegistrationNumber(vehicle.getRegistrationNumber());
        card.setKilometresDriven(vehicle.getKilometresDriven());
        card.setCustomerComplaints(
                request != null && request.customerComplaints() != null && !request.customerComplaints().isBlank()
                        ? request.customerComplaints().trim()
                        : booking.getCustomerComplaints()
        );
        card.setInitialInspectionNotes(
                request != null && request.initialInspectionNotes() != null
                        ? request.initialInspectionNotes().trim()
                        : null
        );
        card.setSelectedServices(booking.getServices());
        card.setEstimatedServiceCost(booking.getEstimatedTotal());
        card.setTotalEstimatedCost(booking.getEstimatedTotal());
        card.setEstimatedCompletionDate(booking.getScheduledDate() != null ? booking.getScheduledDate() : LocalDate.now().plusDays(1));
        card.setStatus(JobCardStatus.OPEN);

        JobCard savedCard = jobCardRepository.save(card);

        for (BookedServiceItem svc : booking.getServices()) {
            WorkAssignment task = new WorkAssignment();
            task.setJobCardId(savedCard.getId());
            task.setBookingId(booking.getId());
            task.setVehicleId(vehicle.getId());
            task.setCustomerId(customer.getId());
            task.setServiceId(svc.getServiceId());
            task.setDepartmentId(svc.getDepartmentId());
            task.setDepartmentName(svc.getDepartmentName());
            task.setTaskTitle(svc.getServiceName());
            task.setTaskDescription("Booked service under " + svc.getDepartmentName());
            task.setVehicleSummary(vehicle.getManufacturingYear() + " " + vehicle.getBrand() + " " + vehicle.getModel());
            task.setRegistrationNumber(vehicle.getRegistrationNumber());
            task.setEstimatedCost(svc.getBasePrice());
            task.setEstimatedDurationMinutes(svc.getEstimatedDurationMinutes());
            task.setStatus(WorkAssignmentStatus.PENDING);
            assignmentRepository.save(task);
        }

        if (booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.CONFIRMED) {
            booking.setStatus(BookingStatus.VEHICLE_RECEIVED);
            if (booking.getReceivedAt() == null) {
                booking.setReceivedAt(Instant.now());
            }
            notificationService.notify(
                    customer.getId(),
                    NotificationType.VEHICLE_RECEIVED,
                    "Vehicle Received & Job Card Opened",
                    "Job Card " + savedCard.getJobCardNumber() + " is now open for your "
                            + savedCard.getVehicleYear() + " " + savedCard.getVehicleBrand() + " " + savedCard.getVehicleModel() + ".",
                    savedCard.getId()
            );
        }
        booking.setJobCardId(savedCard.getId());
        bookingRepository.save(booking);

        return toResponse(savedCard);
    }

    public List<JobCardResponse> listAllJobCards() {
        return jobCardRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    public List<CustomerJobCardResponse> listCustomerJobCards(String customerId) {
        return jobCardRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toCustomerResponse)
                .toList();
    }

    public CustomerJobCardResponse getCustomerJobCard(String jobCardId, String customerId) {
        JobCard card = jobCardRepository.findById(jobCardId)
                .orElseThrow(() -> new ResourceNotFoundException("Job card not found"));
        if (!card.getCustomerId().equals(customerId)) {
            throw new BusinessException("You do not have permission to view this job card", HttpStatus.FORBIDDEN);
        }
        return toCustomerResponse(card);
    }

    public List<JobCardResponse> listVehicleHistory(String vehicleId, String actingCustomerId, boolean isAdmin) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        if (!isAdmin && !vehicle.getCustomerId().equals(actingCustomerId)) {
            throw new BusinessException("You do not have permission to view this vehicle's history", HttpStatus.FORBIDDEN);
        }
        return jobCardRepository.findAllByVehicleIdOrderByCreatedAtDesc(vehicleId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<VehicleServiceHistoryResponse> listCustomerVehicleHistoryDetailed(String vehicleId, String customerId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        if (!vehicle.getCustomerId().equals(customerId)) {
            throw new BusinessException("You do not have permission to view this vehicle's history", HttpStatus.FORBIDDEN);
        }

        return jobCardRepository.findAllByVehicleIdOrderByCreatedAtDesc(vehicleId).stream()
                .filter(card -> card.getStatus() == JobCardStatus.COMPLETED)
                .map(card -> {
                    List<WorkAssignment> tasks = assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(card.getId());
                    List<String> servicesPerformed = card.getSelectedServices().stream()
                            .map(BookedServiceItem::getServiceName)
                            .toList();
                    List<String> partsReplaced = tasks.stream()
                            .flatMap(t -> t.getPartsUsed().stream())
                            .map(PartUsage::getPartName)
                            .toList();
                    List<String> notes = tasks.stream()
                            .flatMap(t -> t.getMechanicNotes().stream())
                            .map(n -> n.getNote())
                            .toList();
                    Invoice inv = invoiceRepository.findByJobCardId(card.getId()).orElse(null);
                    BigDecimal amountPaid = (inv != null && inv.getPaymentStatus() == InvoicePaymentStatus.PAID)
                            ? inv.getFinalAmount()
                            : BigDecimal.ZERO;

                    return new VehicleServiceHistoryResponse(
                            card.getId(),
                            card.getJobCardNumber(),
                            card.getDeliveredAt() != null ? card.getDeliveredAt() : card.getCreatedAt(),
                            servicesPerformed,
                            partsReplaced,
                            amountPaid,
                            card.getTotalEstimatedCost(),
                            inv != null ? inv.getId() : null,
                            inv != null ? inv.getInvoiceNumber() : null,
                            inv != null ? inv.getPaymentStatus() : null,
                            notes
                    );
                })
                .toList();
    }

    public JobCardResponse getJobCard(String jobCardId, String actingCustomerId, boolean isAdmin) {
        JobCard card = jobCardRepository.findById(jobCardId)
                .orElseThrow(() -> new ResourceNotFoundException("Job card not found"));
        if (!isAdmin && !card.getCustomerId().equals(actingCustomerId)) {
            throw new BusinessException("You do not have permission to view this job card", HttpStatus.FORBIDDEN);
        }
        return toResponse(card);
    }

    public JobCardResponse updateJobCard(String jobCardId, UpdateJobCardRequest request) {
        JobCard card = jobCardRepository.findById(jobCardId)
                .orElseThrow(() -> new ResourceNotFoundException("Job card not found"));
        if (card.getStatus() == JobCardStatus.COMPLETED) {
            throw new BusinessException("Completed job cards cannot be edited", HttpStatus.BAD_REQUEST);
        }
        if (request.initialInspectionNotes() != null) {
            card.setInitialInspectionNotes(request.initialInspectionNotes().trim());
        }
        if (request.customerComplaints() != null) {
            card.setCustomerComplaints(request.customerComplaints().trim());
        }
        if (request.estimatedServiceCost() != null) {
            card.setEstimatedServiceCost(request.estimatedServiceCost());
        }
        JobCard saved = jobCardRepository.save(card);
        JobCard synced = progressService.syncJobCardProgress(saved.getId());
        return toResponse(synced != null ? synced : saved);
    }

    public JobCardResponse addRecommendation(String jobCardId, RecommendationRequest request) {
        JobCard card = jobCardRepository.findById(jobCardId)
                .orElseThrow(() -> new ResourceNotFoundException("Job card not found"));
        if (card.getStatus() == JobCardStatus.COMPLETED) {
            throw new BusinessException("Cannot add recommendations to a completed job card", HttpStatus.BAD_REQUEST);
        }
        // Admin cannot auto-approve on behalf of customer unless explicitly false; defaults to awaiting customer approval
        AdditionalRecommendation rec = new AdditionalRecommendation(
                request.description().trim(),
                request.estimatedCost(),
                false
        );
        card.getAdditionalRecommendations().add(rec);
        jobCardRepository.save(card);
        JobCard synced = progressService.syncJobCardProgress(card.getId());

        notificationService.notify(
                card.getCustomerId(),
                NotificationType.RECOMMENDATION_ADDED,
                "Additional Repair Recommendation Requires Approval",
                "The workshop recommended: \"" + rec.getDescription() + "\" (est. ₹" + rec.getEstimatedCost()
                        + ") for " + card.getJobCardNumber() + ". Please approve or decline in your Repair Tracker.",
                card.getId()
        );

        return toResponse(synced != null ? synced : card);
    }

    public CustomerJobCardResponse respondToRecommendation(
            String jobCardId,
            String recommendationId,
            String customerId,
            boolean approved
    ) {
        JobCard card = jobCardRepository.findById(jobCardId)
                .orElseThrow(() -> new ResourceNotFoundException("Job card not found"));
        if (!card.getCustomerId().equals(customerId)) {
            throw new BusinessException("You do not have permission to respond to this recommendation", HttpStatus.FORBIDDEN);
        }
        if (card.getStatus() == JobCardStatus.COMPLETED) {
            throw new BusinessException("Recommendations cannot be modified after final delivery", HttpStatus.BAD_REQUEST);
        }

        AdditionalRecommendation target = card.getAdditionalRecommendations().stream()
                .filter(r -> r.getId().equals(recommendationId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Repair recommendation not found"));

        target.setApproved(approved);
        target.setDeclined(!approved);
        target.setCustomerRespondedAt(Instant.now());
        jobCardRepository.save(card);
        JobCard synced = progressService.syncJobCardProgress(card.getId());

        return toCustomerResponse(synced != null ? synced : card);
    }

    public JobCardResponse confirmVehicleDelivery(String jobCardId, String actingAdminId) {
        JobCard card = jobCardRepository.findById(jobCardId)
                .orElseThrow(() -> new ResourceNotFoundException("Job card not found"));

        if (card.getStatus() == JobCardStatus.COMPLETED) {
            throw new BusinessException("Vehicle delivery has already been confirmed", HttpStatus.BAD_REQUEST);
        }

        List<WorkAssignment> assignments = assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(jobCardId);
        if (assignments.isEmpty()) {
            throw new BusinessException("Cannot confirm delivery on a job card with no work assignments", HttpStatus.BAD_REQUEST);
        }
        boolean anyIncomplete = assignments.stream()
                .anyMatch(a -> a.getStatus() != WorkAssignmentStatus.COMPLETED);
        if (anyIncomplete) {
            throw new BusinessException(
                    "All work assignments must be COMPLETED before confirming final vehicle delivery",
                    HttpStatus.BAD_REQUEST
            );
        }

        Instant now = Instant.now();
        card.setStatus(JobCardStatus.COMPLETED);
        card.setDeliveredAt(now);
        card.setDeliveryConfirmedByAdminId(actingAdminId);
        JobCard saved = jobCardRepository.save(card);

        if (card.getBookingId() != null) {
            bookingRepository.findById(card.getBookingId()).ifPresent(booking -> {
                booking.setStatus(BookingStatus.COMPLETED);
                booking.setCompletedAt(now);
                bookingRepository.save(booking);
            });
        }

        notificationService.notify(
                card.getCustomerId(),
                NotificationType.VEHICLE_READY,
                "Vehicle Delivery Confirmed",
                "Final delivery for " + card.getJobCardNumber() + " (" + card.getVehicleYear() + " "
                        + card.getVehicleBrand() + " " + card.getVehicleModel()
                        + ") is confirmed. You may now leave a service review.",
                card.getId()
        );

        return toResponse(saved);
    }

    private JobCardResponse toResponse(JobCard card) {
        List<WorkAssignmentResponse> tasks = assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(card.getId())
                .stream()
                .map(WorkAssignmentResponse::from)
                .toList();
        return JobCardResponse.from(card, tasks);
    }

    private CustomerJobCardResponse toCustomerResponse(JobCard card) {
        Booking booking = card.getBookingId() != null
                ? bookingRepository.findById(card.getBookingId()).orElse(null)
                : null;
        List<CustomerTaskProgressResponse> tasks = assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(card.getId())
                .stream()
                .map(CustomerTaskProgressResponse::from)
                .toList();
        int completedCount = (int) tasks.stream()
                .filter(t -> t.status() == WorkAssignmentStatus.COMPLETED)
                .count();
        int pendingCount = tasks.size() - completedCount;
        Invoice invoice = invoiceRepository.findByJobCardId(card.getId()).orElse(null);

        return new CustomerJobCardResponse(
                card.getId(),
                card.getJobCardNumber(),
                card.getBookingId(),
                booking != null ? booking.getStatus() : null,
                booking != null ? booking.getReceivedAt() : null,
                card.getVehicleBrand(),
                card.getVehicleModel(),
                card.getVehicleYear(),
                card.getRegistrationNumber(),
                card.getCustomerComplaints(),
                card.getInitialInspectionNotes(),
                card.getSelectedServices(),
                card.getAdditionalRecommendations(),
                card.getEstimatedServiceCost(),
                card.getAdditionalPartsCost(),
                card.getTotalEstimatedCost(),
                card.getStatus(),
                card.getEstimatedCompletionDate(),
                card.getDeliveredAt(),
                tasks.size(),
                completedCount,
                pendingCount,
                tasks,
                invoice != null ? invoice.getId() : null,
                card.getCreatedAt()
        );
    }

    private String generateJobCardNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String rand = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "JC-" + datePart + "-" + rand;
    }
}
