package com.autocare.vehicle.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.jobcard.dto.JobCardResponse;
import com.autocare.jobcard.service.JobCardService;
import com.autocare.vehicle.dto.VehicleRequest;
import com.autocare.vehicle.dto.VehicleResponse;
import com.autocare.vehicle.service.VehicleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminVehicleController {

    private final VehicleService vehicleService;
    private final JobCardService jobCardService;

    public AdminVehicleController(VehicleService vehicleService, JobCardService jobCardService) {
        this.vehicleService = vehicleService;
        this.jobCardService = jobCardService;
    }

    @GetMapping("/customers/{customerId}/vehicles")
    public ApiResponse<List<VehicleResponse>> listCustomerVehicles(@PathVariable String customerId) {
        return ApiResponse.ok(vehicleService.listCustomerVehicles(customerId));
    }

    @PostMapping("/customers/{customerId}/vehicles")
    public ResponseEntity<ApiResponse<VehicleResponse>> addCustomerVehicle(
            @PathVariable String customerId,
            @Valid @RequestBody VehicleRequest request
    ) {
        VehicleResponse created = vehicleService.createVehicleForCustomer(customerId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vehicle added for customer", created));
    }

    @PutMapping("/vehicles/{vehicleId}")
    public ApiResponse<VehicleResponse> updateVehicle(
            @PathVariable String vehicleId,
            @Valid @RequestBody VehicleRequest request
    ) {
        return ApiResponse.ok(
                "Vehicle updated",
                vehicleService.updateVehicle(vehicleId, null, true, request)
        );
    }

    @GetMapping("/vehicles/{vehicleId}/history")
    public ApiResponse<List<JobCardResponse>> getVehicleHistory(@PathVariable String vehicleId) {
        return ApiResponse.ok(jobCardService.listVehicleHistory(vehicleId, null, true));
    }
}
