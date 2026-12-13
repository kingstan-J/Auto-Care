package com.autocare.review.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.review.dto.CreateReviewRequest;
import com.autocare.review.dto.ReviewResponse;
import com.autocare.review.service.ReviewService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ApiResponse<List<ReviewResponse>> listPublicReviews() {
        return ApiResponse.ok(reviewService.listPublicReviews());
    }

    @GetMapping("/me/eligible")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<Map<String, String>>> listEligible(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(reviewService.listEligibleCompletedServices(currentUser.getUserId()));
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<ReviewResponse>> submitReview(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateReviewRequest request
    ) {
        ReviewResponse created = reviewService.submitReview(
                currentUser.getUserId(),
                currentUser.getFullName(),
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thank you for your verified review", created));
    }
}
