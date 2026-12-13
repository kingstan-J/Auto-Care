package com.autocare.inspection.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.inspection.dto.CreateInspectionRequest;
import com.autocare.inspection.dto.VehicleInspectionResponse;
import com.autocare.inspection.service.InspectionService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inspections/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerInspectionController {

    private final InspectionService inspectionService;

    public CustomerInspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<VehicleInspectionResponse>> requestInspection(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateInspectionRequest request
    ) {
        VehicleInspectionResponse created = inspectionService.requestInspection(request, currentUser.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vehicle inspection requested", created));
    }

    @GetMapping
    public ApiResponse<List<VehicleInspectionResponse>> listMyInspections(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(inspectionService.listCustomerInspections(currentUser.getUserId()));
    }
}
