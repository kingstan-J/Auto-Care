package com.autocare.loyalty.dto;

import java.time.Instant;
import java.util.List;

public record LoyaltyDashboardResponse(
        String customerId,
        String referralCode,
        long availablePoints,
        long totalEarnedPoints,
        long totalRedeemedPoints,
        String tier,
        List<RewardCatalogItem> rewardsCatalog,
        List<TransactionItem> transactions,
        List<RedemptionItem> redemptions
) {
    public record RewardCatalogItem(
            String rewardCode,
            String title,
            String description,
            long pointsRequired,
            boolean eligible
    ) {
    }

    public record TransactionItem(
            String id,
            String sourceType,
            long pointsDelta,
            String description,
            Instant createdAt
    ) {
    }

    public record RedemptionItem(
            String id,
            String rewardCode,
            String rewardTitle,
            long pointsSpent,
            String voucherCode,
            String status,
            Instant createdAt
    ) {
    }
}
