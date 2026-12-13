package com.autocare.customer.dto;

public record CustomerDashboardResponse(
        long myVehiclesCount,
        long myBookingsCount,
        long serviceHistoryCount,
        long myOrdersCount,
        long myUsedCarListingsCount,
        long myInvoicesCount
) {
}
