package com.autocare.vehicle.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.jobcard.service.JobCardService;
import com.autocare.security.AuthenticatedUser;
import com.autocare.vehicle.dto.VehicleRequest;
import com.autocare.vehicle.dto.VehicleResponse;
import com.autocare.vehicle.dto.VehicleServiceHistoryResponse;
import com.autocare.vehicle.service.VehicleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/vehicles/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerVehicleController {

    private final VehicleService vehicleService;
    private final JobCardService jobCardService;

    public CustomerVehicleController(VehicleService vehicleService, JobCardService jobCardService) {
        this.vehicleService = vehicleService;
        this.jobCardService = jobCardService;
    }

    @GetMapping
    public ApiResponse<List<VehicleResponse>> listMyVehicles(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResponse.ok(vehicleService.listCustomerVehicles(currentUser.getUserId()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<VehicleResponse>> addVehicle(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody VehicleRequest request
    ) {
        VehicleResponse created = vehicleService.createVehicleForCustomer(currentUser.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vehicle added to your garage", created));
    }

    @PutMapping("/{vehicleId}")
    public ApiResponse<VehicleResponse> updateVehicle(
            @PathVariable String vehicleId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody VehicleRequest request
    ) {
        return ApiResponse.ok(
                "Vehicle updated",
                vehicleService.updateVehicle(vehicleId, currentUser.getUserId(), false, request)
        );
    }

    @DeleteMapping("/{vehicleId}")
    public ApiResponse<Void> deleteVehicle(
            @PathVariable String vehicleId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        vehicleService.deleteCustomerVehicle(vehicleId, currentUser.getUserId());
        return ApiResponse.ok("Vehicle removed from your garage", null);
    }

    @GetMapping("/{vehicleId}/history")
    public ApiResponse<List<VehicleServiceHistoryResponse>> getVehicleHistory(
            @PathVariable String vehicleId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(
                jobCardService.listCustomerVehicleHistoryDetailed(vehicleId, currentUser.getUserId())
        );
    }
}
