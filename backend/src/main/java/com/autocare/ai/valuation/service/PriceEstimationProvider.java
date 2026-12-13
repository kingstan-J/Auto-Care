package com.autocare.ai.valuation.service;

import com.autocare.ai.valuation.dto.PriceEstimateRequest;
import com.autocare.ai.valuation.dto.PriceEstimateResponse;

public interface PriceEstimationProvider {

    boolean isConfigured();

    PriceEstimateResponse estimateWithExternalModel(PriceEstimateRequest request);
}
