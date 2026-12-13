package com.autocare.maintenance.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.maintenance.dto.MaintenanceReminderRequest;
import com.autocare.maintenance.dto.MaintenanceReminderResponse;
import com.autocare.maintenance.service.MaintenanceReminderService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/maintenance-reminders/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerMaintenanceReminderController {

    private final MaintenanceReminderService reminderService;

    public CustomerMaintenanceReminderController(MaintenanceReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    public ApiResponse<List<MaintenanceReminderResponse>> listMyReminders(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(value = "vehicleId", required = false) String vehicleId
    ) {
        return ApiResponse.ok(reminderService.listCustomerReminders(currentUser.getUserId(), vehicleId));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MaintenanceReminderResponse>> createReminder(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody MaintenanceReminderRequest request
    ) {
        MaintenanceReminderResponse created = reminderService.createReminder(currentUser.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Maintenance reminder created", created));
    }

    @PostMapping("/defaults/{vehicleId}")
    public ResponseEntity<ApiResponse<List<MaintenanceReminderResponse>>> generateDefaults(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String vehicleId
    ) {
        List<MaintenanceReminderResponse> created =
                reminderService.generateDefaultsForVehicle(currentUser.getUserId(), vehicleId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Standard maintenance reminders initialized", created));
    }

    @PutMapping("/{reminderId}")
    public ApiResponse<MaintenanceReminderResponse> updateReminder(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String reminderId,
            @Valid @RequestBody MaintenanceReminderRequest request
    ) {
        return ApiResponse.ok(
                "Maintenance reminder updated",
                reminderService.updateReminder(reminderId, currentUser.getUserId(), request)
        );
    }

    @PatchMapping("/{reminderId}/complete")
    public ApiResponse<MaintenanceReminderResponse> markServiced(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String reminderId,
            @RequestBody(required = false) Map<String, Long> body
    ) {
        Long odometerKm = body != null ? body.get("completedOdometerKm") : null;
        return ApiResponse.ok(
                "Service logged and next reminder cycle scheduled",
                reminderService.markServiced(reminderId, currentUser.getUserId(), odometerKm)
        );
    }

    @DeleteMapping("/{reminderId}")
    public ApiResponse<Void> deleteReminder(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String reminderId
    ) {
        reminderService.deleteReminder(reminderId, currentUser.getUserId());
        return ApiResponse.ok("Maintenance reminder deleted", null);
    }
}
