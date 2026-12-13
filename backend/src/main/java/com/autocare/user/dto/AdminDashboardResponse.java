package com.autocare.user.dto;

import java.math.BigDecimal;

public record AdminDashboardResponse(
        long totalCustomers,
        long totalMechanics,
        long activeMechanics,
        long todaysBookings,
        long pendingJobs,
        long completedJobs,
        BigDecimal revenueOverview
) {
}
