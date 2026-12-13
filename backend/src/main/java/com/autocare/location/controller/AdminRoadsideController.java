package com.autocare.location.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.location.dto.RoadsideAssistanceResponse;
import com.autocare.location.dto.UpdateRoadsideStatusRequest;
import com.autocare.location.service.RoadsideAssistanceService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/roadside")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRoadsideController {

    private final RoadsideAssistanceService roadsideService;

    public AdminRoadsideController(RoadsideAssistanceService roadsideService) {
        this.roadsideService = roadsideService;
    }

    @GetMapping
    public ApiResponse<List<RoadsideAssistanceResponse>> listAll() {
        return ApiResponse.ok(roadsideService.listAllRequests());
    }

    @PatchMapping("/{requestId}/status")
    public ApiResponse<RoadsideAssistanceResponse> updateStatus(
            @PathVariable String requestId,
            @Valid @RequestBody UpdateRoadsideStatusRequest request
    ) {
        return ApiResponse.ok("Roadside dispatch status updated", roadsideService.updateStatus(requestId, request));
    }
}
