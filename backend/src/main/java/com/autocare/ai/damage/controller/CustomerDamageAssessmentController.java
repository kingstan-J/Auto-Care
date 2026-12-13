package com.autocare.ai.damage.controller;

import com.autocare.ai.damage.dto.DamageAssessmentResponse;
import com.autocare.ai.damage.service.DamageAssessmentService;
import com.autocare.common.api.ApiResponse;
import com.autocare.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/damage-assessments/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerDamageAssessmentController {

    private final DamageAssessmentService damageAssessmentService;

    public CustomerDamageAssessmentController(DamageAssessmentService damageAssessmentService) {
        this.damageAssessmentService = damageAssessmentService;
    }

    @GetMapping
    public ApiResponse<List<DamageAssessmentResponse>> listMyAssessments(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(damageAssessmentService.listCustomerAssessments(currentUser.getUserId()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<DamageAssessmentResponse>> analyzeVehiclePhoto(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "vehicleId", required = false) String vehicleId,
            @RequestParam(value = "notes", required = false) String notes
    ) {
        DamageAssessmentResponse created = damageAssessmentService.assessPhoto(
                currentUser.getUserId(),
                file,
                vehicleId,
                notes
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vehicle photo assessment saved", created));
    }
}
