package com.pugazhtex.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.pugazhtex.model.Role;
import com.pugazhtex.repository.UserRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Short-lived Caffeine cache (60s TTL) for validating JWT tokenVersion and accountStatus
 * on every authenticated request without hitting MySQL per request.
 * Entries are explicitly evicted on password change, password reset, logout-all, and deactivation.
 */
@Component
public class UserSessionCache {

    public record UserSessionState(int tokenVersion, String accountStatus, Role role) {}

    private final UserRepository userRepository;
    private final Cache<Long, UserSessionState> cache;

    public UserSessionCache(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofSeconds(60))
                .maximumSize(10_000)
                .build();
    }

    public UserSessionState getSessionState(Long userId) {
        if (userId == null) {
            return null;
        }
        UserSessionState cached = cache.getIfPresent(userId);
        if (cached != null) {
            return cached;
        }
        return userRepository.findById(userId)
                .map(user -> {
                    UserSessionState state = new UserSessionState(
                            user.getTokenVersion(),
                            user.getAccountStatus(),
                            user.getRole()
                    );
                    cache.put(userId, state);
                    return state;
                })
                .orElse(null);
    }

    public void evict(Long userId) {
        if (userId != null) {
            cache.invalidate(userId);
        }
    }

    public void clearAll() {
        cache.invalidateAll();
    }
}
