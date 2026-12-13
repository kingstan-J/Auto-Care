package com.autocare.customer.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.customer.dto.CustomerDashboardResponse;
import com.autocare.customer.dto.CustomerProfileResponse;
import com.autocare.customer.dto.UpdateCustomerProfileRequest;
import com.autocare.customer.service.CustomerService;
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
@RequestMapping("/api/v1/customers/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    public ApiResponse<CustomerProfileResponse> getMyProfile(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResponse.ok(customerService.getOwnProfile(currentUser.getUserId()));
    }

    @PutMapping
    public ApiResponse<CustomerProfileResponse> updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateCustomerProfileRequest request
    ) {
        return ApiResponse.ok(
                "Customer profile updated",
                customerService.updateOwnProfile(currentUser.getUserId(), request)
        );
    }

    @GetMapping("/dashboard")
    public ApiResponse<CustomerDashboardResponse> getDashboard(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResponse.ok(customerService.getDashboardSummary(currentUser.getUserId()));
    }
}
