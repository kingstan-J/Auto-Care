package com.autocare.assignment.service;

import com.autocare.assignment.dto.AssignMechanicRequest;
import com.autocare.assignment.dto.CreateWorkAssignmentRequest;
import com.autocare.assignment.dto.WorkAssignmentResponse;
import com.autocare.assignment.model.PartUsage;
import com.autocare.assignment.model.ReassignmentAudit;
import com.autocare.assignment.model.TaskNote;
import com.autocare.assignment.model.WorkAssignment;
import com.autocare.assignment.model.WorkAssignmentStatus;
import com.autocare.assignment.repository.WorkAssignmentRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.jobcard.service.WorkshopProgressService;
import com.autocare.mechanic.model.MechanicProfile;
import com.autocare.mechanic.repository.MechanicProfileRepository;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.service.model.WorkshopService;
import com.autocare.service.repository.WorkshopServiceRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class WorkAssignmentService {

    private final WorkAssignmentRepository assignmentRepository;
    private final JobCardRepository jobCardRepository;
    private final UserRepository userRepository;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final WorkshopServiceRepository serviceRepository;
    private final ServiceDepartmentRepository departmentRepository;
    private final WorkshopProgressService progressService;
    private final NotificationService notificationService;

    public WorkAssignmentService(
            WorkAssignmentRepository assignmentRepository,
            JobCardRepository jobCardRepository,
            UserRepository userRepository,
            MechanicProfileRepository mechanicProfileRepository,
            WorkshopServiceRepository serviceRepository,
            ServiceDepartmentRepository departmentRepository,
            WorkshopProgressService progressService,
            NotificationService notificationService
    ) {
        this.assignmentRepository = assignmentRepository;
        this.jobCardRepository = jobCardRepository;
        this.userRepository = userRepository;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.serviceRepository = serviceRepository;
        this.departmentRepository = departmentRepository;
        this.progressService = progressService;
        this.notificationService = notificationService;
    }

    public List<WorkAssignmentResponse> listAllAssignments() {
        return assignmentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(WorkAssignmentResponse::from)
                .toList();
    }

    public List<WorkAssignmentResponse> listAssignmentsForJobCard(String jobCardId) {
        return assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(jobCardId).stream()
                .map(WorkAssignmentResponse::from)
                .toList();
    }

    public List<WorkAssignmentResponse> listAssignmentsForMechanic(String mechanicId) {
        return assignmentRepository.findAllByMechanicIdOrderByCreatedAtDesc(mechanicId).stream()
                .map(WorkAssignmentResponse::from)
                .toList();
    }

    public WorkAssignmentResponse getAssignmentForMechanic(String assignmentId, String mechanicId) {
        WorkAssignment task = getOwnedTask(assignmentId, mechanicId);
        return WorkAssignmentResponse.from(task);
    }

    public WorkAssignmentResponse addTaskToJobCard(String jobCardId, CreateWorkAssignmentRequest request) {
        JobCard card = jobCardRepository.findById(jobCardId)
                .orElseThrow(() -> new ResourceNotFoundException("Job card not found"));
        if (card.getStatus() == JobCardStatus.COMPLETED) {
            throw new BusinessException("Cannot add tasks to a completed job card", HttpStatus.BAD_REQUEST);
        }

        WorkAssignment task = new WorkAssignment();
        task.setJobCardId(card.getId());
        task.setBookingId(card.getBookingId());
        task.setVehicleId(card.getVehicleId());
        task.setCustomerId(card.getCustomerId());
        task.setVehicleSummary(card.getVehicleYear() + " " + card.getVehicleBrand() + " " + card.getVehicleModel());
        task.setRegistrationNumber(card.getRegistrationNumber());

        if (request.serviceId() != null && !request.serviceId().isBlank()) {
            WorkshopService svc = serviceRepository.findById(request.serviceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Service not found"));
            task.setServiceId(svc.getId());
            task.setDepartmentId(svc.getDepartmentId());
            departmentRepository.findById(svc.getDepartmentId())
                    .ifPresent(dept -> task.setDepartmentName(dept.getName()));
        } else if (request.departmentId() != null && !request.departmentId().isBlank()) {
            ServiceDepartment dept = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
            task.setDepartmentId(dept.getId());
            task.setDepartmentName(dept.getName());
        }

        task.setTaskTitle(request.taskTitle().trim());
        task.setTaskDescription(trimToNull(request.taskDescription()));
        task.setEstimatedCost(request.estimatedCost() != null ? request.estimatedCost() : BigDecimal.ZERO);
        task.setEstimatedDurationMinutes(request.estimatedDurationMinutes());
        task.setStatus(WorkAssignmentStatus.PENDING);

        if (request.mechanicId() != null && !request.mechanicId().isBlank()) {
            applyMechanicAssignment(task, request.mechanicId());
        }

        WorkAssignment saved = assignmentRepository.save(task);
        progressService.syncJobCardProgress(card.getId());
        return WorkAssignmentResponse.from(saved);
    }

    public WorkAssignmentResponse assignMechanic(String assignmentId, AssignMechanicRequest request) {
        WorkAssignment task = getById(assignmentId);
        if (task.getStatus() == WorkAssignmentStatus.COMPLETED) {
            throw new BusinessException("Completed tasks cannot be assigned", HttpStatus.BAD_REQUEST);
        }
        if (task.getMechanicId() != null && !task.getMechanicId().isBlank() && task.getStatus() != WorkAssignmentStatus.REJECTED) {
            throw new BusinessException("Task already has an assigned mechanic. Use reassign to change mechanics with an audit record.", HttpStatus.CONFLICT);
        }

        applyMechanicAssignment(task, request.mechanicId());
        WorkAssignment saved = assignmentRepository.save(task);
        progressService.syncJobCardProgress(saved.getJobCardId());
        return WorkAssignmentResponse.from(saved);
    }

    public WorkAssignmentResponse reassignMechanic(
            String assignmentId,
            AssignMechanicRequest request,
            String actingAdminId
    ) {
        WorkAssignment task = getById(assignmentId);
        if (task.getStatus() == WorkAssignmentStatus.COMPLETED) {
            throw new BusinessException("Completed tasks cannot be reassigned", HttpStatus.BAD_REQUEST);
        }
        if (request.reason() == null || request.reason().isBlank()) {
            throw new BusinessException("A reason is required when reassigning a mechanic task", HttpStatus.BAD_REQUEST);
        }

        String prevId = task.getMechanicId();
        String prevName = task.getMechanicName();
        if (prevId != null && prevId.equals(request.mechanicId())) {
            throw new BusinessException("Task is already assigned to this mechanic", HttpStatus.BAD_REQUEST);
        }

        User newMechanic = loadActiveMechanic(request.mechanicId());
        MechanicProfile newProfile = mechanicProfileRepository.findByUserId(newMechanic.getId()).orElse(null);

        task.getReassignmentHistory().add(new ReassignmentAudit(
                prevId,
                prevName,
                newMechanic.getId(),
                newMechanic.getFullName(),
                request.reason().trim(),
                actingAdminId
        ));

        task.setMechanicId(newMechanic.getId());
        task.setMechanicName(newMechanic.getFullName());
        task.setMechanicEmployeeCode(newProfile != null ? newProfile.getEmployeeCode() : null);
        task.setStatus(WorkAssignmentStatus.ASSIGNED);
        task.setRejectionReason(null);
        task.setAssignedAt(Instant.now());
        task.setAcceptedAt(null);
        task.setStartedAt(null);

        WorkAssignment saved = assignmentRepository.save(task);
        progressService.syncJobCardProgress(saved.getJobCardId());
        return WorkAssignmentResponse.from(saved);
    }

    // --- Mechanic self-service actions ---

    public WorkAssignmentResponse acceptTask(String assignmentId, String mechanicId) {
        WorkAssignment task = getOwnedTask(assignmentId, mechanicId);
        if (task.getStatus() != WorkAssignmentStatus.ASSIGNED) {
            throw new BusinessException("Only ASSIGNED tasks can be accepted", HttpStatus.BAD_REQUEST);
        }
        task.setStatus(WorkAssignmentStatus.ACCEPTED);
        task.setAcceptedAt(Instant.now());
        WorkAssignment saved = assignmentRepository.save(task);
        progressService.syncJobCardProgress(saved.getJobCardId());
        return WorkAssignmentResponse.from(saved);
    }

    public WorkAssignmentResponse rejectTask(String assignmentId, String mechanicId, String reason) {
        WorkAssignment task = getOwnedTask(assignmentId, mechanicId);
        if (task.getStatus() != WorkAssignmentStatus.ASSIGNED && task.getStatus() != WorkAssignmentStatus.ACCEPTED) {
            throw new BusinessException("Only ASSIGNED or ACCEPTED tasks can be rejected", HttpStatus.BAD_REQUEST);
        }
        task.setStatus(WorkAssignmentStatus.REJECTED);
        task.setRejectionReason(reason.trim());
        WorkAssignment saved = assignmentRepository.save(task);
        progressService.syncJobCardProgress(saved.getJobCardId());
        return WorkAssignmentResponse.from(saved);
    }

    public WorkAssignmentResponse startWork(String assignmentId, String mechanicId) {
        WorkAssignment task = getOwnedTask(assignmentId, mechanicId);
        if (task.getStatus() != WorkAssignmentStatus.ACCEPTED
                && task.getStatus() != WorkAssignmentStatus.ON_HOLD
                && task.getStatus() != WorkAssignmentStatus.ASSIGNED) {
            throw new BusinessException("Task must be ASSIGNED, ACCEPTED, or ON_HOLD to start work", HttpStatus.BAD_REQUEST);
        }
        Instant now = Instant.now();
        if (task.getAcceptedAt() == null) {
            task.setAcceptedAt(now);
        }
        if (task.getStartedAt() == null) {
            task.setStartedAt(now);
        }
        task.setStatus(WorkAssignmentStatus.IN_PROGRESS);
        WorkAssignment saved = assignmentRepository.save(task);
        progressService.syncJobCardProgress(saved.getJobCardId());
        notificationService.notify(
                saved.getCustomerId(),
                NotificationType.REPAIR_PROGRESS,
                "Service Work Started",
                "Work has started on \"" + saved.getTaskTitle() + "\" for your " + saved.getVehicleSummary() + ".",
                saved.getJobCardId()
        );
        return WorkAssignmentResponse.from(saved);
    }

    public WorkAssignmentResponse holdTask(String assignmentId, String mechanicId, String note) {
        WorkAssignment task = getOwnedTask(assignmentId, mechanicId);
        if (task.getStatus() != WorkAssignmentStatus.IN_PROGRESS) {
            throw new BusinessException("Only IN_PROGRESS tasks can be placed ON_HOLD", HttpStatus.BAD_REQUEST);
        }
        task.setStatus(WorkAssignmentStatus.ON_HOLD);
        if (note != null && !note.isBlank()) {
            User mech = userRepository.findById(mechanicId).orElse(null);
            task.getMechanicNotes().add(new TaskNote(
                    mechanicId,
                    mech != null ? mech.getFullName() : task.getMechanicName(),
                    "[ON HOLD] " + note.trim()
            ));
        }
        WorkAssignment saved = assignmentRepository.save(task);
        progressService.syncJobCardProgress(saved.getJobCardId());
        return WorkAssignmentResponse.from(saved);
    }

    public WorkAssignmentResponse addNote(String assignmentId, String mechanicId, String note) {
        WorkAssignment task = getOwnedTask(assignmentId, mechanicId);
        User mech = userRepository.findById(mechanicId).orElse(null);
        task.getMechanicNotes().add(new TaskNote(
                mechanicId,
                mech != null ? mech.getFullName() : task.getMechanicName(),
                note.trim()
        ));
        return WorkAssignmentResponse.from(assignmentRepository.save(task));
    }

    public WorkAssignmentResponse reportPartUsed(
            String assignmentId,
            String mechanicId,
            String partName,
            String partNumber,
            int quantity,
            BigDecimal unitCost
    ) {
        WorkAssignment task = getOwnedTask(assignmentId, mechanicId);
        if (task.getStatus() == WorkAssignmentStatus.COMPLETED || task.getStatus() == WorkAssignmentStatus.REJECTED) {
            throw new BusinessException("Cannot report parts on a completed or rejected task", HttpStatus.BAD_REQUEST);
        }
        task.getPartsUsed().add(new PartUsage(partName.trim(), trimToNull(partNumber), quantity, unitCost));
        WorkAssignment saved = assignmentRepository.save(task);
        progressService.syncJobCardProgress(saved.getJobCardId());
        return WorkAssignmentResponse.from(saved);
    }

    public WorkAssignmentResponse addPhoto(String assignmentId, String mechanicId, String photoType, String url) {
        WorkAssignment task = getOwnedTask(assignmentId, mechanicId);
        if ("BEFORE".equals(photoType)) {
            task.getBeforePhotos().add(url.trim());
        } else {
            task.getAfterPhotos().add(url.trim());
        }
        return WorkAssignmentResponse.from(assignmentRepository.save(task));
    }

    public WorkAssignmentResponse completeTask(String assignmentId, String mechanicId) {
        WorkAssignment task = getOwnedTask(assignmentId, mechanicId);
        if (task.getStatus() != WorkAssignmentStatus.IN_PROGRESS) {
            throw new BusinessException("Only IN_PROGRESS tasks can be marked as COMPLETED", HttpStatus.BAD_REQUEST);
        }
        task.setStatus(WorkAssignmentStatus.COMPLETED);
        task.setCompletedAt(Instant.now());
        WorkAssignment saved = assignmentRepository.save(task);
        progressService.syncJobCardProgress(saved.getJobCardId());
        notificationService.notify(
                saved.getCustomerId(),
                NotificationType.REPAIR_PROGRESS,
                "Service Task Completed",
                "Task \"" + saved.getTaskTitle() + "\" for your " + saved.getVehicleSummary() + " has been completed.",
                saved.getJobCardId()
        );
        return WorkAssignmentResponse.from(saved);
    }

    private void applyMechanicAssignment(WorkAssignment task, String mechanicId) {
        User mechanic = loadActiveMechanic(mechanicId);
        MechanicProfile profile = mechanicProfileRepository.findByUserId(mechanic.getId()).orElse(null);
        task.setMechanicId(mechanic.getId());
        task.setMechanicName(mechanic.getFullName());
        task.setMechanicEmployeeCode(profile != null ? profile.getEmployeeCode() : null);
        task.setStatus(WorkAssignmentStatus.ASSIGNED);
        task.setRejectionReason(null);
        task.setAssignedAt(Instant.now());
    }

    private User loadActiveMechanic(String mechanicId) {
        User mechanic = userRepository.findById(mechanicId)
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic user not found"));
        if (mechanic.getRole() != Role.MECHANIC) {
            throw new BusinessException("Selected user is not a mechanic", HttpStatus.BAD_REQUEST);
        }
        if (!mechanic.isActive()) {
            throw new BusinessException("Cannot assign work to a deactivated mechanic", HttpStatus.BAD_REQUEST);
        }
        return mechanic;
    }

    private WorkAssignment getById(String assignmentId) {
        return assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Work assignment not found"));
    }

    private WorkAssignment getOwnedTask(String assignmentId, String mechanicId) {
        WorkAssignment task = getById(assignmentId);
        if (task.getMechanicId() == null || !task.getMechanicId().equals(mechanicId)) {
            throw new BusinessException("You do not have permission to access or modify another mechanic's assignment", HttpStatus.FORBIDDEN);
        }
        return task;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
