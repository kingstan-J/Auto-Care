package com.autocare.inspection.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.inspection.dto.UpdateInspectionFindingsRequest;
import com.autocare.inspection.dto.VehicleInspectionResponse;
import com.autocare.inspection.service.InspectionService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inspections/mechanic")
@PreAuthorize("hasRole('MECHANIC')")
public class MechanicInspectionController {

    private final InspectionService inspectionService;

    public MechanicInspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @GetMapping
    public ApiResponse<List<VehicleInspectionResponse>> listAssignedInspections(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(inspectionService.listMechanicInspections(currentUser.getUserId()));
    }

    @PutMapping("/{inspectionId}/findings")
    public ApiResponse<VehicleInspectionResponse> saveFindings(
            @PathVariable String inspectionId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateInspectionFindingsRequest request
    ) {
        return ApiResponse.ok(
                "Inspection observations saved",
                inspectionService.updateMechanicFindings(inspectionId, currentUser.getUserId(), request, false)
        );
    }

    @PostMapping("/{inspectionId}/complete")
    public ApiResponse<VehicleInspectionResponse> completeInspection(
            @PathVariable String inspectionId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateInspectionFindingsRequest request
    ) {
        return ApiResponse.ok(
                "Inspection completed and sent for admin review",
                inspectionService.updateMechanicFindings(inspectionId, currentUser.getUserId(), request, true)
        );
    }
}
