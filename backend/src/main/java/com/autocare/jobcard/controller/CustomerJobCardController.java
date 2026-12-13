package com.autocare.jobcard.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.jobcard.dto.CustomerJobCardResponse;
import com.autocare.jobcard.dto.RecommendationApprovalRequest;
import com.autocare.jobcard.service.JobCardService;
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
@RequestMapping("/api/v1/jobcards/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerJobCardController {

    private final JobCardService jobCardService;

    public CustomerJobCardController(JobCardService jobCardService) {
        this.jobCardService = jobCardService;
    }

    @GetMapping
    public ApiResponse<List<CustomerJobCardResponse>> listMyJobCards(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(jobCardService.listCustomerJobCards(currentUser.getUserId()));
    }

    @GetMapping("/{jobCardId}")
    public ApiResponse<CustomerJobCardResponse> getMyJobCard(
            @PathVariable String jobCardId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(jobCardService.getCustomerJobCard(jobCardId, currentUser.getUserId()));
    }

    @PatchMapping("/{jobCardId}/recommendations/{recommendationId}")
    public ApiResponse<CustomerJobCardResponse> respondToRecommendation(
            @PathVariable String jobCardId,
            @PathVariable String recommendationId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody RecommendationApprovalRequest request
    ) {
        boolean approved = Boolean.TRUE.equals(request.approved());
        return ApiResponse.ok(
                approved ? "Additional repair approved" : "Additional repair declined",
                jobCardService.respondToRecommendation(
                        jobCardId,
                        recommendationId,
                        currentUser.getUserId(),
                        approved
                )
        );
    }
}
