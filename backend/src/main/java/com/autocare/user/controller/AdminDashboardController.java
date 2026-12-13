package com.autocare.user.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.security.AuthenticatedUser;
import com.autocare.user.dto.AccountStatusRequest;
import com.autocare.user.dto.AdminDashboardResponse;
import com.autocare.user.dto.UserSummaryResponse;
import com.autocare.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final UserService userService;

    public AdminDashboardController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<AdminDashboardResponse> getDashboardOverview() {
        return ApiResponse.ok(userService.getAdminDashboardStats());
    }

    @PatchMapping("/users/{userId}/status")
    public ApiResponse<UserSummaryResponse> updateUserStatus(
            @PathVariable String userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AccountStatusRequest request
    ) {
        UserSummaryResponse updated = userService.setAccountActiveStatus(
                userId,
                currentUser.getUserId(),
                Boolean.TRUE.equals(request.active())
        );
        return ApiResponse.ok(
                updated.active() ? "Account activated" : "Account deactivated",
                updated
        );
    }
}
