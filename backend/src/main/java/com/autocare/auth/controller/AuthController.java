package com.autocare.auth.controller;

import com.autocare.auth.dto.AuthResponse;
import com.autocare.auth.dto.ForgotPasswordRequest;
import com.autocare.auth.dto.LoginRequest;
import com.autocare.auth.dto.RegisterRequest;
import com.autocare.auth.dto.ResetPasswordRequest;
import com.autocare.auth.service.AuthService;
import com.autocare.common.api.ApiResponse;
import com.autocare.security.AuthenticatedUser;
import com.autocare.user.dto.UserSummaryResponse;
import com.autocare.user.model.Role;
import com.autocare.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletResponse response
    ) {
        AuthResponse auth = authService.registerCustomer(request, response);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Customer account registered successfully", auth));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        return ApiResponse.ok("Login successful", authService.login(request, null, response));
    }

    @PostMapping("/admin/login")
    public ApiResponse<AuthResponse> adminLogin(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        return ApiResponse.ok("Admin login successful", authService.login(request, Role.ADMIN, response));
    }

    @PostMapping("/mechanic/login")
    public ApiResponse<AuthResponse> mechanicLogin(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        return ApiResponse.ok("Mechanic login successful", authService.login(request, Role.MECHANIC, response));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(request, response);
        return ApiResponse.ok("Logged out successfully", null);
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.requestPasswordReset(request.email());
        return ApiResponse.ok(
                "If an account exists for that email, password reset instructions have been sent.",
                null
        );
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.token(), request.newPassword());
        return ApiResponse.ok("Your password has been reset successfully. Please sign in.", null);
    }

    @GetMapping("/me")
    public ApiResponse<UserSummaryResponse> getCurrentUser(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResponse.ok(userService.getOwnSummary(currentUser.getUserId()));
    }

    @GetMapping("/csrf")
    public ApiResponse<Map<String, String>> csrf(HttpServletRequest request) {
        CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (token != null) {
            return ApiResponse.ok(Map.of(
                    "status", "CSRF token issued",
                    "token", token.getToken(),
                    "headerName", token.getHeaderName()
            ));
        }
        return ApiResponse.ok(Map.of("status", "CSRF token issued"));
    }
}
