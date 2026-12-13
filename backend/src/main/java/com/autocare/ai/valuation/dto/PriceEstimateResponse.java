package com.autocare.ai.valuation.dto;

import java.math.BigDecimal;
import java.util.List;

public record PriceEstimateResponse(
        String status,
        String source,
        boolean approximateOnly,
        BigDecimal approximateMinPrice,
        BigDecimal approximateMaxPrice,
        BigDecimal approximateMidPrice,
        String currency,
        int comparableListingsCount,
        String confidenceNote,
        String disclaimer,
        List<String> modelFeaturesUsed
) {
}
