package com.autocare.analytics.controller;

import com.autocare.analytics.dto.GarageAnalyticsResponse;
import com.autocare.analytics.service.GarageAnalyticsService;
import com.autocare.common.api.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAnalyticsController {

    private final GarageAnalyticsService analyticsService;

    public AdminAnalyticsController(GarageAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping
    public ApiResponse<GarageAnalyticsResponse> getLiveAnalytics() {
        return ApiResponse.ok(analyticsService.buildLiveAnalytics());
    }
}
