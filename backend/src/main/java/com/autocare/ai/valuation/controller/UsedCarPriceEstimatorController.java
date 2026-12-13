package com.autocare.ai.valuation.controller;

import com.autocare.ai.valuation.dto.PriceEstimateRequest;
import com.autocare.ai.valuation.dto.PriceEstimateResponse;
import com.autocare.ai.valuation.service.UsedCarPriceEstimatorService;
import com.autocare.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/used-cars/estimate-price")
public class UsedCarPriceEstimatorController {

    private final UsedCarPriceEstimatorService estimatorService;

    public UsedCarPriceEstimatorController(UsedCarPriceEstimatorService estimatorService) {
        this.estimatorService = estimatorService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> getArchitecture() {
        return ApiResponse.ok(estimatorService.getIntegrationArchitecture());
    }

    @PostMapping
    public ApiResponse<PriceEstimateResponse> estimate(@Valid @RequestBody PriceEstimateRequest request) {
        return ApiResponse.ok(estimatorService.estimatePrice(request));
    }
}
