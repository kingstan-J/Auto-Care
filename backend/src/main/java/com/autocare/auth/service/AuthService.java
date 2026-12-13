package com.autocare.auth.service;

import com.autocare.auth.dto.AuthResponse;
import com.autocare.auth.dto.LoginRequest;
import com.autocare.auth.dto.RegisterRequest;
import com.autocare.auth.model.PasswordResetToken;
import com.autocare.auth.model.RevokedToken;
import com.autocare.auth.repository.PasswordResetTokenRepository;
import com.autocare.auth.repository.RevokedTokenRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.config.AppProperties;
import com.autocare.customer.service.CustomerService;
import com.autocare.loyalty.service.LoyaltyService;
import com.autocare.notification.service.EmailNotificationService;
import com.autocare.security.JwtAuthenticationFilter;
import com.autocare.security.JwtService;
import com.autocare.user.dto.UserSummaryResponse;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CustomerService customerService;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailNotificationService emailNotificationService;
    private final LoyaltyService loyaltyService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AppProperties appProperties;

    public AuthService(
            UserRepository userRepository,
            CustomerService customerService,
            RevokedTokenRepository revokedTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailNotificationService emailNotificationService,
            LoyaltyService loyaltyService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            AppProperties appProperties
    ) {
        this.userRepository = userRepository;
        this.customerService = customerService;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailNotificationService = emailNotificationService;
        this.loyaltyService = loyaltyService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.appProperties = appProperties;
    }

    public AuthResponse registerCustomer(RegisterRequest request, HttpServletResponse response) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("An account with this email already exists", HttpStatus.CONFLICT);
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        user.setActive(true);

        User saved = userRepository.save(user);
        customerService.createProfileForUser(saved.getId(), request.address(), request.city());
        loyaltyService.getOrCreateAccount(saved.getId());
        loyaltyService.applyReferralOnRegistration(saved.getId(), request.referralCode());
        emailNotificationService.sendRegistrationConfirmation(saved);

        return issueSession(saved, response);
    }

    public void requestPasswordReset(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        userRepository.findByEmailIgnoreCase(normalized).ifPresent(user -> {
            byte[] randomBytes = new byte[32];
            new SecureRandom().nextBytes(randomBytes);
            String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
            String tokenHash = sha256Hex(rawToken);

            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setUserId(user.getId());
            resetToken.setTokenHash(tokenHash);
            resetToken.setExpiresAt(Instant.now().plus(Duration.ofMinutes(15)));
            resetToken.setUsed(false);
            PasswordResetToken saved = passwordResetTokenRepository.save(resetToken);

            emailNotificationService.sendPasswordReset(user, rawToken, saved.getId());
        });
    }

    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BusinessException("Reset token is required", HttpStatus.BAD_REQUEST);
        }
        String hash = sha256Hex(rawToken.trim());
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessException("Invalid or expired password reset token", HttpStatus.BAD_REQUEST));

        if (token.isUsed() || token.getExpiresAt().isBefore(Instant.now())) {
            throw new BusinessException("Invalid or expired password reset token", HttpStatus.BAD_REQUEST);
        }

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new BusinessException("Account no longer exists", HttpStatus.NOT_FOUND));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.incrementTokenVersion();
        userRepository.save(user);

        token.setUsed(true);
        passwordResetTokenRepository.save(token);
    }

    public static String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public AuthResponse login(LoginRequest request, Role requiredRole, HttpServletResponse response) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BusinessException("Invalid email or password", HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException("Invalid email or password", HttpStatus.UNAUTHORIZED);
        }

        if (!user.isActive()) {
            throw new BusinessException(
                    "Your account has been deactivated. Contact the workshop administrator.",
                    HttpStatus.FORBIDDEN
            );
        }

        if (requiredRole != null && user.getRole() != requiredRole) {
            throw new BusinessException(
                    "Access denied for this login portal. Required role: " + requiredRole.name(),
                    HttpStatus.FORBIDDEN
            );
        }

        return issueSession(user, response);
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        String token = jwtAuthenticationFilter.resolveToken(request);
        if (token != null && !token.isBlank()) {
            try {
                Claims claims = jwtService.parseClaims(token);
                String jti = jwtService.extractJti(claims);
                if (jti != null && !revokedTokenRepository.existsByJti(jti)) {
                    revokedTokenRepository.save(new RevokedToken(
                            jti,
                            jwtService.extractUserId(claims),
                            jwtService.extractExpiration(claims)
                    ));
                }
            } catch (JwtException | IllegalStateException ignored) {
                // Token already invalid or expired; still clear cookie and context
            }
        }

        clearAuthCookie(response);
        SecurityContextHolder.clearContext();
    }

    private AuthResponse issueSession(User user, HttpServletResponse response) {
        String token = jwtService.generateToken(user);
        long expirationMs = appProperties.getJwt().getExpirationMs();

        ResponseCookie cookie = ResponseCookie.from(appProperties.getJwt().getCookieName(), token)
                .httpOnly(true)
                .secure(appProperties.getJwt().isCookieSecure())
                .sameSite(appProperties.getJwt().getCookieSameSite())
                .path("/")
                .maxAge(Duration.ofMillis(expirationMs))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return new AuthResponse(token, "Bearer", expirationMs, UserSummaryResponse.from(user));
    }

    private void clearAuthCookie(HttpServletResponse response) {
        ResponseCookie cleared = ResponseCookie.from(appProperties.getJwt().getCookieName(), "")
                .httpOnly(true)
                .secure(appProperties.getJwt().isCookieSecure())
                .sameSite(appProperties.getJwt().getCookieSameSite())
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cleared.toString());
    }
}
