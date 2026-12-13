package com.autocare.ai.valuation.service;

import com.autocare.ai.valuation.dto.PriceEstimateRequest;
import com.autocare.ai.valuation.dto.PriceEstimateResponse;
import com.autocare.config.AppProperties;
import com.autocare.usedcar.model.UsedCarListing;
import com.autocare.usedcar.model.UsedCarListingStatus;
import com.autocare.usedcar.repository.UsedCarListingRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class UsedCarPriceEstimatorService {

    private static final int MIN_REAL_COMPARABLES = 3;
    private static final String APPROX_DISCLAIMER =
            "Approximate indicative values only — never a guaranteed offer or appraisal. Final resale pricing depends on physical inspection, maintenance history, and regional demand.";

    private final PriceEstimationProvider priceEstimationProvider;
    private final UsedCarListingRepository listingRepository;
    private final AppProperties appProperties;

    public UsedCarPriceEstimatorService(
            PriceEstimationProvider priceEstimationProvider,
            UsedCarListingRepository listingRepository,
            AppProperties appProperties
    ) {
        this.priceEstimationProvider = priceEstimationProvider;
        this.listingRepository = listingRepository;
        this.appProperties = appProperties;
    }

    public PriceEstimateResponse estimatePrice(PriceEstimateRequest request) {
        if (priceEstimationProvider.isConfigured()) {
            return priceEstimationProvider.estimateWithExternalModel(request);
        }

        List<BigDecimal> comparablePrices = listingRepository.findAll().stream()
                .filter(item -> item.getStatus() == UsedCarListingStatus.ACTIVE
                        || item.getStatus() == UsedCarListingStatus.SOLD)
                .filter(item -> item.getBrand() != null
                        && item.getBrand().equalsIgnoreCase(request.brand().trim()))
                .filter(item -> item.getModel() != null
                        && item.getModel().equalsIgnoreCase(request.model().trim()))
                .map(UsedCarListing::getExpectedPrice)
                .filter(p -> p != null && p.compareTo(BigDecimal.ZERO) > 0)
                .sorted(Comparator.naturalOrder())
                .toList();

        if (comparablePrices.size() >= MIN_REAL_COMPARABLES) {
            BigDecimal min = comparablePrices.get(0).setScale(2, RoundingMode.HALF_UP);
            BigDecimal max = comparablePrices.get(comparablePrices.size() - 1).setScale(2, RoundingMode.HALF_UP);
            BigDecimal sum = comparablePrices.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal mean = sum.divide(BigDecimal.valueOf(comparablePrices.size()), 2, RoundingMode.HALF_UP);

            return new PriceEstimateResponse(
                    "ESTIMATED_FROM_REAL_COMPARABLES",
                    "AutoCare Marketplace Verified Comparables",
                    true,
                    min,
                    max,
                    mean,
                    appProperties.getRazorpay().getCurrency(),
                    comparablePrices.size(),
                    "Derived strictly from " + comparablePrices.size() + " real marketplace listings matching "
                            + request.brand().trim() + " " + request.model().trim()
                            + " (external trained ML model endpoint not connected).",
                    APPROX_DISCLAIMER,
                    HttpMlPriceEstimationProvider.featureNames()
            );
        }

        return new PriceEstimateResponse(
                "MODEL_NOT_CONFIGURED",
                "Integration Architecture Ready (No Synthetic Guess)",
                true,
                null,
                null,
                null,
                appProperties.getRazorpay().getCurrency(),
                comparablePrices.size(),
                "No trained external ML pricing endpoint (AI_VALUATION_API_URL) is connected and only "
                        + comparablePrices.size() + " matching marketplace listing(s) exist (minimum "
                        + MIN_REAL_COMPARABLES + " required). AutoCare refuses to invent synthetic market prices.",
                APPROX_DISCLAIMER,
                HttpMlPriceEstimationProvider.featureNames()
        );
    }

    public Map<String, Object> getIntegrationArchitecture() {
        return Map.of(
                "mlProviderConfigured", priceEstimationProvider.isConfigured(),
                "providerName", appProperties.getAi().getValuation().getProviderName(),
                "minimumDatabaseComparables", MIN_REAL_COMPARABLES,
                "requiredInputFeatures", HttpMlPriceEstimationProvider.featureNames(),
                "expectedResponseFields", List.of(
                        "approximateMinPrice",
                        "approximateMaxPrice",
                        "approximateMidPrice",
                        "currency",
                        "comparableCount",
                        "confidenceNote"
                ),
                "policy", "Approximate indicative ranges only; synthetic hardcoded valuations are disabled."
        );
    }
}
