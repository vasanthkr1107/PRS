package com.pugazhtex.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Fails application startup immediately in the 'prod' profile if mandatory
 * security configuration is missing or insecure (wildcards / non-HTTPS CORS).
 */
@Component
@Profile("prod")
public class ProdConfigValidator {

    private final String dbPassword;
    private final String jwtSecret;
    private final String corsAllowedOrigins;

    public ProdConfigValidator(
            @Value("${spring.datasource.password:}") String dbPassword,
            @Value("${app.jwt.secret:}") String jwtSecret,
            @Value("${app.cors.allowed-origins:}") String corsAllowedOrigins) {
        this.dbPassword = dbPassword;
        this.jwtSecret = jwtSecret;
        this.corsAllowedOrigins = corsAllowedOrigins;
    }

    @PostConstruct
    public void validateProductionConfig() {
        if (dbPassword == null || dbPassword.isBlank()) {
            throw new IllegalStateException("PRODUCTION STARTUP ABORTED: Environment variable DB_PASSWORD must be set.");
        }

        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("PRODUCTION STARTUP ABORTED: Environment variable APP_JWT_SECRET must be set.");
        }
        if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("PRODUCTION STARTUP ABORTED: APP_JWT_SECRET must be at least 32 bytes.");
        }

        if (corsAllowedOrigins == null || corsAllowedOrigins.isBlank()) {
            throw new IllegalStateException("PRODUCTION STARTUP ABORTED: Environment variable APP_CORS_ALLOWED_ORIGINS must be set.");
        }

        List<String> origins = Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        if (origins.isEmpty()) {
            throw new IllegalStateException("PRODUCTION STARTUP ABORTED: APP_CORS_ALLOWED_ORIGINS must contain at least one exact https:// origin.");
        }

        for (String origin : origins) {
            if (origin.contains("*")) {
                throw new IllegalStateException("PRODUCTION STARTUP ABORTED: Wildcard CORS origin '" + origin + "' is forbidden in prod.");
            }
            if (!origin.startsWith("https://")) {
                throw new IllegalStateException("PRODUCTION STARTUP ABORTED: CORS origin '" + origin + "' must use exact https:// scheme in prod.");
            }
        }
    }
}
