package com.autocare.jobcard.controller;

import com.autocare.assignment.dto.CreateWorkAssignmentRequest;
import com.autocare.assignment.dto.WorkAssignmentResponse;
import com.autocare.assignment.service.WorkAssignmentService;
import com.autocare.common.api.ApiResponse;
import com.autocare.jobcard.dto.JobCardResponse;
import com.autocare.jobcard.dto.RecommendationRequest;
import com.autocare.jobcard.dto.UpdateJobCardRequest;
import com.autocare.jobcard.service.JobCardService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/v1/admin/jobcards")
@PreAuthorize("hasRole('ADMIN')")
public class AdminJobCardController {

    private final JobCardService jobCardService;
    private final WorkAssignmentService assignmentService;

    public AdminJobCardController(JobCardService jobCardService, WorkAssignmentService assignmentService) {
        this.jobCardService = jobCardService;
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public ApiResponse<List<JobCardResponse>> listAllJobCards() {
        return ApiResponse.ok(jobCardService.listAllJobCards());
    }

    @GetMapping("/{jobCardId}")
    public ApiResponse<JobCardResponse> getJobCard(@PathVariable String jobCardId) {
        return ApiResponse.ok(jobCardService.getJobCard(jobCardId, null, true));
    }

    @PutMapping("/{jobCardId}")
    public ApiResponse<JobCardResponse> updateJobCard(
            @PathVariable String jobCardId,
            @Valid @RequestBody UpdateJobCardRequest request
    ) {
        return ApiResponse.ok("Job card updated", jobCardService.updateJobCard(jobCardId, request));
    }

    @PostMapping("/{jobCardId}/recommendations")
    public ApiResponse<JobCardResponse> addRecommendation(
            @PathVariable String jobCardId,
            @Valid @RequestBody RecommendationRequest request
    ) {
        return ApiResponse.ok(
                "Repair recommendation added",
                jobCardService.addRecommendation(jobCardId, request)
        );
    }

    @PostMapping("/{jobCardId}/assignments")
    public ResponseEntity<ApiResponse<WorkAssignmentResponse>> addAssignment(
            @PathVariable String jobCardId,
            @Valid @RequestBody CreateWorkAssignmentRequest request
    ) {
        WorkAssignmentResponse created = assignmentService.addTaskToJobCard(jobCardId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Work assignment added to job card", created));
    }

    @PostMapping("/{jobCardId}/deliver")
    public ApiResponse<JobCardResponse> confirmDelivery(
            @PathVariable String jobCardId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(
                "Final vehicle delivery confirmed",
                jobCardService.confirmVehicleDelivery(jobCardId, currentUser.getUserId())
        );
    }
}
