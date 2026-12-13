package com.autocare.analytics.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record GarageAnalyticsResponse(
        String dataSourceNote,
        List<MonthlyRevenuePoint> monthlyRevenue,
        List<DailyBookingPoint> dailyBookings,
        long completedJobs,
        long pendingJobs,
        long inProgressJobs,
        List<PopularServiceMetric> popularServices,
        List<MechanicWorkloadMetric> mechanicWorkload,
        SparePartsSalesSummary sparePartsSales,
        List<StockAlertItem> stockAlerts,
        List<CustomerGrowthPoint> customerGrowth,
        long totalCustomers,
        Map<String, Long> inspectionStats
) {
    public record MonthlyRevenuePoint(
            String month,
            BigDecimal serviceRevenue,
            BigDecimal partsRevenue,
            BigDecimal totalRevenue
    ) {
    }

    public record DailyBookingPoint(
            String date,
            long bookingsCount
    ) {
    }

    public record PopularServiceMetric(
            String serviceName,
            long bookingCount,
            BigDecimal estimatedValue
    ) {
    }

    public record MechanicWorkloadMetric(
            String mechanicId,
            String mechanicName,
            boolean available,
            long activeTasks,
            long completedTasks,
            long totalTasks
    ) {
    }

    public record SparePartsSalesSummary(
            long totalOrders,
            long paidOrders,
            long deliveredOrders,
            BigDecimal totalPartsRevenue,
            List<TopProductMetric> topProducts
    ) {
    }

    public record TopProductMetric(
            String productId,
            String productName,
            long unitsSold,
            BigDecimal revenue
    ) {
    }

    public record StockAlertItem(
            String productId,
            String sku,
            String name,
            int stockQuantity,
            String severity
    ) {
    }

    public record CustomerGrowthPoint(
            String month,
            long newCustomers
    ) {
    }
}
