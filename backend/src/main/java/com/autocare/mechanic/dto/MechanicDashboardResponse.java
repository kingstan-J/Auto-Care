package com.autocare.mechanic.dto;

public record MechanicDashboardResponse(
        long assignedJobsCount,
        long pendingTasksCount,
        long inProgressTasksCount,
        long completedTasksCount,
        long workHistoryCount
) {
}
