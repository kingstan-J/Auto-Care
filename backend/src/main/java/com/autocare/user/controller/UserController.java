package com.autocare.user.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.security.AuthenticatedUser;
import com.autocare.user.dto.ChangePasswordRequest;
import com.autocare.user.dto.UpdateOwnProfileRequest;
import com.autocare.user.dto.UserSummaryResponse;
import com.autocare.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<UserSummaryResponse> getMyProfile(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResponse.ok(userService.getOwnSummary(currentUser.getUserId()));
    }

    @PutMapping
    public ApiResponse<UserSummaryResponse> updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateOwnProfileRequest request
    ) {
        return ApiResponse.ok(
                "Profile updated successfully",
                userService.updateOwnProfile(currentUser.getUserId(), request)
        );
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userService.changeOwnPassword(currentUser.getUserId(), request);
        return ApiResponse.ok("Password updated successfully. Please sign in again.", null);
    }
}
