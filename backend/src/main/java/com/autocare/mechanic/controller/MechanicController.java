package com.autocare.mechanic.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.mechanic.dto.MechanicDashboardResponse;
import com.autocare.mechanic.dto.MechanicProfileResponse;
import com.autocare.mechanic.dto.UpdateMechanicSelfRequest;
import com.autocare.mechanic.service.MechanicService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mechanics/me")
@PreAuthorize("hasRole('MECHANIC')")
public class MechanicController {

    private final MechanicService mechanicService;

    public MechanicController(MechanicService mechanicService) {
        this.mechanicService = mechanicService;
    }

    @GetMapping
    public ApiResponse<MechanicProfileResponse> getMyProfile(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResponse.ok(mechanicService.getOwnProfile(currentUser.getUserId()));
    }

    @PutMapping
    public ApiResponse<MechanicProfileResponse> updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateMechanicSelfRequest request
    ) {
        return ApiResponse.ok(
                "Mechanic profile updated",
                mechanicService.updateOwnProfile(currentUser.getUserId(), request)
        );
    }

    @GetMapping("/dashboard")
    public ApiResponse<MechanicDashboardResponse> getDashboard(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResponse.ok(mechanicService.getDashboardSummary(currentUser.getUserId()));
    }
}
