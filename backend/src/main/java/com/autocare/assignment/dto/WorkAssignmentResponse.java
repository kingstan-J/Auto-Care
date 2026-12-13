package com.autocare.assignment.dto;

import com.autocare.assignment.model.PartUsage;
import com.autocare.assignment.model.ReassignmentAudit;
import com.autocare.assignment.model.TaskNote;
import com.autocare.assignment.model.WorkAssignment;
import com.autocare.assignment.model.WorkAssignmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record WorkAssignmentResponse(
        String id,
        String jobCardId,
        String bookingId,
        String vehicleId,
        String customerId,
        String serviceId,
        String departmentId,
        String departmentName,
        String taskTitle,
        String taskDescription,
        String vehicleSummary,
        String registrationNumber,
        BigDecimal estimatedCost,
        int estimatedDurationMinutes,
        String mechanicId,
        String mechanicName,
        String mechanicEmployeeCode,
        WorkAssignmentStatus status,
        String rejectionReason,
        List<TaskNote> mechanicNotes,
        List<String> beforePhotos,
        List<String> afterPhotos,
        List<PartUsage> partsUsed,
        List<ReassignmentAudit> reassignmentHistory,
        Instant assignedAt,
        Instant acceptedAt,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt
) {
    public static WorkAssignmentResponse from(WorkAssignment task) {
        return new WorkAssignmentResponse(
                task.getId(),
                task.getJobCardId(),
                task.getBookingId(),
                task.getVehicleId(),
                task.getCustomerId(),
                task.getServiceId(),
                task.getDepartmentId(),
                task.getDepartmentName(),
                task.getTaskTitle(),
                task.getTaskDescription(),
                task.getVehicleSummary(),
                task.getRegistrationNumber(),
                task.getEstimatedCost(),
                task.getEstimatedDurationMinutes(),
                task.getMechanicId(),
                task.getMechanicName(),
                task.getMechanicEmployeeCode(),
                task.getStatus(),
                task.getRejectionReason(),
                task.getMechanicNotes(),
                task.getBeforePhotos(),
                task.getAfterPhotos(),
                task.getPartsUsed(),
                task.getReassignmentHistory(),
                task.getAssignedAt(),
                task.getAcceptedAt(),
                task.getStartedAt(),
                task.getCompletedAt(),
                task.getCreatedAt()
        );
    }
}
