package com.autocare.mechanic.dto;

import com.autocare.assignment.dto.WorkAssignmentResponse;

import java.util.List;

public record MechanicPerformanceResponse(
        String mechanicUserId,
        String fullName,
        String employeeCode,
        long totalAssignedCount,
        long activeCount,
        long completedCount,
        long rejectedCount,
        double completionRatePercent,
        List<WorkAssignmentResponse> recentAssignments
) {
}
