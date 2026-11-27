package com.pugazhtex.config;

import com.pugazhtex.model.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtils {

    public static final long DEFAULT_MEMBER_EXPIRATION_MS = 8L * 60 * 60 * 1000; // 8 hours
    public static final long DEFAULT_ADMIN_EXPIRATION_MS = 2L * 60 * 60 * 1000;  // 2 hours

    private final SecretKey key;
    private final long memberExpirationMs;
    private final long adminExpirationMs;

    @Autowired
    public JwtUtils(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.member-expiration-ms:28800000}") long memberExpirationMs,
            @Value("${app.jwt.admin-expiration-ms:7200000}") long adminExpirationMs) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("APP_JWT_SECRET must be configured and non-empty.");
        }
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalArgumentException(
                    "APP_JWT_SECRET must be at least 32 bytes (256 bits) for HMAC-SHA256 signing; got " + secretBytes.length + " bytes."
            );
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
        this.memberExpirationMs = memberExpirationMs;
        this.adminExpirationMs = adminExpirationMs;
    }

    public JwtUtils(String secret, long expirationMs) {
        this(secret, expirationMs, expirationMs);
    }

    public String generateToken(Long userId, String email, Role role) {
        return generateToken(userId, email, role, 0);
    }

    public String generateToken(Long userId, String email, Role role, int tokenVersion) {
        Date now = new Date();
        long ttlMs = (role == Role.ADMIN) ? adminExpirationMs : memberExpirationMs;
        Date expiryDate = new Date(now.getTime() + ttlMs);

        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("role", role.name())
                .claim("tokenVersion", tokenVersion)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(key)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public Claims getClaims(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public String getEmailFromToken(String token) {
        return getClaims(token).getSubject();
    }

    public Long getUserIdFromToken(String token) {
        Object val = getClaims(token).get("userId");
        if (val instanceof Number) {
            return ((Number) val).longValue();
        }
        return null;
    }

    public Role getRoleFromToken(String token) {
        String roleStr = (String) getClaims(token).get("role");
        return Role.valueOf(roleStr);
    }

    public Integer getTokenVersionFromToken(String token) {
        Object val = getClaims(token).get("tokenVersion");
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        return null;
    }
}
