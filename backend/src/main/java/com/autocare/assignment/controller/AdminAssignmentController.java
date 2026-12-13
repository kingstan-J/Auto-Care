package com.autocare.assignment.controller;

import com.autocare.assignment.dto.AssignMechanicRequest;
import com.autocare.assignment.dto.WorkAssignmentResponse;
import com.autocare.assignment.service.WorkAssignmentService;
import com.autocare.common.api.ApiResponse;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/assignments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAssignmentController {

    private final WorkAssignmentService assignmentService;

    public AdminAssignmentController(WorkAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public ApiResponse<List<WorkAssignmentResponse>> listAll() {
        return ApiResponse.ok(assignmentService.listAllAssignments());
    }

    @PatchMapping("/{assignmentId}/assign")
    public ApiResponse<WorkAssignmentResponse> assignMechanic(
            @PathVariable String assignmentId,
            @Valid @RequestBody AssignMechanicRequest request
    ) {
        return ApiResponse.ok(
                "Mechanic assigned to task",
                assignmentService.assignMechanic(assignmentId, request)
        );
    }

    @PatchMapping("/{assignmentId}/reassign")
    public ApiResponse<WorkAssignmentResponse> reassignMechanic(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AssignMechanicRequest request
    ) {
        return ApiResponse.ok(
                "Task reassigned with audit record",
                assignmentService.reassignMechanic(assignmentId, request, currentUser.getUserId())
        );
    }
}
