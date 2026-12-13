package com.autocare.jobcard.dto;

import com.autocare.assignment.model.PartUsage;
import com.autocare.assignment.model.WorkAssignment;
import com.autocare.assignment.model.WorkAssignmentStatus;

import java.util.List;

/**
 * Privacy-preserving task progress view for customers (excludes internal mechanic IDs,
 * employee codes, and internal reassignment audits).
 */
public record CustomerTaskProgressResponse(
        String id,
        String taskTitle,
        String departmentName,
        WorkAssignmentStatus status,
        String assignedSpecialistFirstName,
        List<String> notes,
        List<String> beforePhotos,
        List<String> afterPhotos,
        List<PartUsage> partsUsed
) {
    public static CustomerTaskProgressResponse from(WorkAssignment task) {
        String specialistFirstName = null;
        if (task.getMechanicName() != null && !task.getMechanicName().isBlank()) {
            specialistFirstName = task.getMechanicName().trim().split("\\s+")[0];
        }
        List<String> customerNotes = task.getMechanicNotes().stream()
                .map(n -> n.getNote())
                .toList();
        return new CustomerTaskProgressResponse(
                task.getId(),
                task.getTaskTitle(),
                task.getDepartmentName(),
                task.getStatus(),
                specialistFirstName,
                customerNotes,
                task.getBeforePhotos(),
                task.getAfterPhotos(),
                task.getPartsUsed()
        );
    }
}
