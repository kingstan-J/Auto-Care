package com.autocare.inspection.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.inspection.dto.AssignInspectionMechanicRequest;
import com.autocare.inspection.dto.PublishInspectionRequest;
import com.autocare.inspection.dto.VehicleInspectionResponse;
import com.autocare.inspection.service.InspectionService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/inspections")
@PreAuthorize("hasRole('ADMIN')")
public class AdminInspectionController {

    private final InspectionService inspectionService;

    public AdminInspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @GetMapping
    public ApiResponse<List<VehicleInspectionResponse>> listAllInspections() {
        return ApiResponse.ok(inspectionService.listAllAdminInspections());
    }

    @PatchMapping("/{inspectionId}/assign")
    public ApiResponse<VehicleInspectionResponse> assignMechanic(
            @PathVariable String inspectionId,
            @Valid @RequestBody AssignInspectionMechanicRequest request
    ) {
        return ApiResponse.ok(
                "Mechanic assigned to vehicle inspection",
                inspectionService.assignMechanic(inspectionId, request.mechanicId())
        );
    }

    @PostMapping("/{inspectionId}/publish")
    public ApiResponse<VehicleInspectionResponse> publishInspection(
            @PathVariable String inspectionId,
            @RequestBody(required = false) PublishInspectionRequest request
    ) {
        return ApiResponse.ok(
                "Inspection report reviewed and published",
                inspectionService.publishInspection(inspectionId, request)
        );
    }
}
