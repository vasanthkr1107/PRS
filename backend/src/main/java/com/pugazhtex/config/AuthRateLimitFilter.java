package com.pugazhtex.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Sliding-window IP-based rate limiter backed by a bounded Caffeine cache
 * (expireAfterAccess 15m, max 10,000 keys) protecting authentication endpoints.
 * Uses request.getRemoteAddr() by default and only honors X-Forwarded-For when
 * remoteAddr is explicitly listed in app.trusted-proxies.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> RATE_LIMITED_PATHS = Set.of(
            "/api/auth/member/login",
            "/api/auth/admin/login",
            "/api/auth/member/signup",
            "/api/auth/forgot-password",
            "/api/auth/reset-password"
    );

    private final boolean enabled;
    private final int maxAttempts;
    private final long windowSeconds;
    private final Set<String> trustedProxies;
    private final Cache<String, Deque<Long>> requestTimestamps;

    public AuthRateLimitFilter(
            @Value("${app.security.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.security.rate-limit.max-attempts:10}") int maxAttempts,
            @Value("${app.security.rate-limit.window-seconds:60}") long windowSeconds,
            @Value("${app.trusted-proxies:}") String trustedProxiesStr) {
        this.enabled = enabled;
        this.maxAttempts = maxAttempts;
        this.windowSeconds = windowSeconds;
        this.trustedProxies = Arrays.stream((trustedProxiesStr != null ? trustedProxiesStr : "").split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        this.requestTimestamps = Caffeine.newBuilder()
                .expireAfterAccess(15, TimeUnit.MINUTES)
                .maximumSize(10_000)
                .build();
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        if (!enabled || !"POST".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        if (!RATE_LIMITED_PATHS.contains(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = resolveClientIp(request) + ":" + path;
        long nowEpochSec = Instant.now().getEpochSecond();
        long cutoff = nowEpochSec - windowSeconds;

        Deque<Long> timestamps = requestTimestamps.get(clientKey, k -> new ArrayDeque<>());
        boolean allowed;
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxAttempts) {
                allowed = false;
            } else {
                timestamps.addLast(nowEpochSec);
                allowed = true;
            }
        }

        if (!allowed) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", String.valueOf(windowSeconds));
            response.getWriter().write(
                    "{\"status\":429,\"error\":\"Too many authentication attempts. Please try again later.\"}"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        if (remoteAddr != null && trustedProxies.contains(remoteAddr)) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
        }
        return remoteAddr != null ? remoteAddr : "unknown";
    }

    public void clearBuckets() {
        requestTimestamps.invalidateAll();
    }
}
