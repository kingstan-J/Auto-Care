package com.autocare.mechanic.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.mechanic.dto.CreateMechanicRequest;
import com.autocare.mechanic.dto.MechanicPerformanceResponse;
import com.autocare.mechanic.dto.MechanicProfileResponse;
import com.autocare.mechanic.dto.UpdateMechanicRequest;
import com.autocare.mechanic.service.MechanicService;
import com.autocare.user.dto.AccountStatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/mechanics")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMechanicController {

    private final MechanicService mechanicService;

    public AdminMechanicController(MechanicService mechanicService) {
        this.mechanicService = mechanicService;
    }

    @GetMapping
    public ApiResponse<List<MechanicProfileResponse>> listMechanics() {
        return ApiResponse.ok(mechanicService.listAllMechanics());
    }

    @GetMapping("/{userId}/performance")
    public ApiResponse<MechanicPerformanceResponse> getPerformance(@PathVariable String userId) {
        return ApiResponse.ok(mechanicService.getMechanicPerformance(userId));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MechanicProfileResponse>> createMechanic(
            @Valid @RequestBody CreateMechanicRequest request
    ) {
        MechanicProfileResponse created = mechanicService.createMechanic(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Mechanic account created", created));
    }

    @PutMapping("/{userId}")
    public ApiResponse<MechanicProfileResponse> updateMechanic(
            @PathVariable String userId,
            @Valid @RequestBody UpdateMechanicRequest request
    ) {
        return ApiResponse.ok(
                "Mechanic account updated",
                mechanicService.updateMechanicByAdmin(userId, request)
        );
    }

    @PatchMapping("/{userId}/status")
    public ApiResponse<MechanicProfileResponse> updateMechanicStatus(
            @PathVariable String userId,
            @Valid @RequestBody AccountStatusRequest request
    ) {
        MechanicProfileResponse updated = mechanicService.updateMechanicStatus(
                userId,
                Boolean.TRUE.equals(request.active())
        );
        return ApiResponse.ok(
                updated.active() ? "Mechanic account activated" : "Mechanic account deactivated",
                updated
        );
    }
}
