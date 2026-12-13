package com.autocare.security;

import com.autocare.config.AppProperties;
import com.autocare.user.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final AppProperties appProperties;

    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @PostConstruct
    void checkSecretConfiguration() {
        String secret = appProperties.getJwt().getSecret();
        if (secret == null || secret.isBlank()) {
            log.warn("JWT_SECRET is not configured. Token issuance and validation will reject requests until JWT_SECRET is set.");
        }
    }

    public String generateToken(User user) {
        long now = System.currentTimeMillis();
        long expirationMs = appProperties.getJwt().getExpirationMs();

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .claims(Map.of(
                        "uid", user.getId(),
                        "role", user.getRole().name(),
                        "tv", user.getTokenVersion()
                ))
                .subject(user.getEmail())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUsername(Claims claims) {
        return claims.getSubject();
    }

    public String extractJti(Claims claims) {
        return claims.getId();
    }

    public String extractUserId(Claims claims) {
        Object uid = claims.get("uid");
        return uid != null ? uid.toString() : null;
    }

    public long extractTokenVersion(Claims claims) {
        Object tv = claims.get("tv");
        if (tv instanceof Number num) {
            return num.longValue();
        }
        return -1L;
    }

    public Instant extractExpiration(Claims claims) {
        Date expiration = claims.getExpiration();
        return expiration != null ? expiration.toInstant() : Instant.now();
    }

    public boolean isClaimsValidForUser(Claims claims, AuthenticatedUser user) {
        String username = extractUsername(claims);
        Date expiration = claims.getExpiration();
        long tokenVersion = extractTokenVersion(claims);

        return username != null
                && username.equalsIgnoreCase(user.getEmail())
                && expiration != null
                && expiration.after(new Date())
                && user.isEnabled()
                && tokenVersion == user.getTokenVersion();
    }

    private SecretKey getSigningKey() {
        String secret = appProperties.getJwt().getSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET environment variable is not configured");
        }
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
