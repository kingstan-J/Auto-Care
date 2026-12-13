package com.autocare.assignment.controller;

import com.autocare.assignment.dto.PartUsageRequest;
import com.autocare.assignment.dto.RejectTaskRequest;
import com.autocare.assignment.dto.TaskNoteRequest;
import com.autocare.assignment.dto.TaskPhotoRequest;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mechanics/me/assignments")
@PreAuthorize("hasRole('MECHANIC')")
public class MechanicAssignmentController {

    private final WorkAssignmentService assignmentService;

    public MechanicAssignmentController(WorkAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public ApiResponse<List<WorkAssignmentResponse>> listMyTasks(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(assignmentService.listAssignmentsForMechanic(currentUser.getUserId()));
    }

    @GetMapping("/{assignmentId}")
    public ApiResponse<WorkAssignmentResponse> getTaskDetails(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(assignmentService.getAssignmentForMechanic(assignmentId, currentUser.getUserId()));
    }

    @PatchMapping("/{assignmentId}/accept")
    public ApiResponse<WorkAssignmentResponse> acceptTask(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok("Task accepted", assignmentService.acceptTask(assignmentId, currentUser.getUserId()));
    }

    @PatchMapping("/{assignmentId}/reject")
    public ApiResponse<WorkAssignmentResponse> rejectTask(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody RejectTaskRequest request
    ) {
        return ApiResponse.ok(
                "Task rejected",
                assignmentService.rejectTask(assignmentId, currentUser.getUserId(), request.reason())
        );
    }

    @PatchMapping("/{assignmentId}/start")
    public ApiResponse<WorkAssignmentResponse> startWork(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok("Task started", assignmentService.startWork(assignmentId, currentUser.getUserId()));
    }

    @PatchMapping("/{assignmentId}/hold")
    public ApiResponse<WorkAssignmentResponse> holdTask(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody(required = false) TaskNoteRequest request
    ) {
        return ApiResponse.ok(
                "Task placed on hold",
                assignmentService.holdTask(assignmentId, currentUser.getUserId(), request != null ? request.note() : null)
        );
    }

    @PostMapping("/{assignmentId}/notes")
    public ApiResponse<WorkAssignmentResponse> addNote(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody TaskNoteRequest request
    ) {
        return ApiResponse.ok(
                "Note added",
                assignmentService.addNote(assignmentId, currentUser.getUserId(), request.note())
        );
    }

    @PostMapping("/{assignmentId}/parts-used")
    public ApiResponse<WorkAssignmentResponse> reportPartUsed(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody PartUsageRequest request
    ) {
        return ApiResponse.ok(
                "Part usage recorded",
                assignmentService.reportPartUsed(
                        assignmentId,
                        currentUser.getUserId(),
                        request.partName(),
                        request.partNumber(),
                        request.quantity(),
                        request.unitCost()
                )
        );
    }

    @PostMapping("/{assignmentId}/photos")
    public ApiResponse<WorkAssignmentResponse> addPhoto(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody TaskPhotoRequest request
    ) {
        return ApiResponse.ok(
                "Photo attached to work assignment",
                assignmentService.addPhoto(assignmentId, currentUser.getUserId(), request.photoType(), request.url())
        );
    }

    @PatchMapping("/{assignmentId}/complete")
    public ApiResponse<WorkAssignmentResponse> completeTask(
            @PathVariable String assignmentId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(
                "Task marked as completed",
                assignmentService.completeTask(assignmentId, currentUser.getUserId())
        );
    }
}
