package com.autocare.fuel.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.fuel.dto.CreateFuelLogRequest;
import com.autocare.fuel.dto.FuelLogResponse;
import com.autocare.fuel.service.FuelLogService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/fuel-logs/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerFuelLogController {

    private final FuelLogService fuelLogService;

    public CustomerFuelLogController(FuelLogService fuelLogService) {
        this.fuelLogService = fuelLogService;
    }

    @GetMapping
    public ApiResponse<FuelLogResponse.FuelHistorySummaryResponse> listMyFuelLogs(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(value = "vehicleId", required = false) String vehicleId
    ) {
        return ApiResponse.ok(fuelLogService.getHistory(currentUser.getUserId(), vehicleId));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FuelLogResponse>> createFuelLog(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateFuelLogRequest request
    ) {
        FuelLogResponse created = fuelLogService.recordFuelLog(currentUser.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Fuel mileage log calculated & saved", created));
    }

    @DeleteMapping("/{logId}")
    public ApiResponse<Void> deleteFuelLog(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String logId
    ) {
        fuelLogService.deleteFuelLog(logId, currentUser.getUserId());
        return ApiResponse.ok("Fuel log entry deleted", null);
    }
}
