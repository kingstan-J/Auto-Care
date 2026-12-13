package com.autocare.loyalty.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.loyalty.dto.LoyaltyDashboardResponse;
import com.autocare.loyalty.service.LoyaltyService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/loyalty/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerLoyaltyController {

    private final LoyaltyService loyaltyService;

    public CustomerLoyaltyController(LoyaltyService loyaltyService) {
        this.loyaltyService = loyaltyService;
    }

    @GetMapping
    public ApiResponse<LoyaltyDashboardResponse> getMyLoyalty(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(loyaltyService.getCustomerDashboard(currentUser.getUserId()));
    }

    @PostMapping("/redeem")
    public ApiResponse<LoyaltyDashboardResponse.RedemptionItem> redeemReward(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody RedeemRequest request
    ) {
        return ApiResponse.ok(
                "Reward voucher issued",
                loyaltyService.redeemReward(currentUser.getUserId(), request.rewardCode())
        );
    }

    public record RedeemRequest(@NotBlank(message = "Reward code is required") String rewardCode) {
    }
}
