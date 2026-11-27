package com.pugazhtex.config;

import com.pugazhtex.model.Role;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final UserSessionCache userSessionCache;

    public JwtAuthenticationFilter(JwtUtils jwtUtils, UserSessionCache userSessionCache) {
        this.jwtUtils = jwtUtils;
        this.userSessionCache = userSessionCache;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String token = parseJwt(request);
        if (token != null && jwtUtils.validateToken(token)) {
            Claims claims = jwtUtils.getClaims(token);
            String email = claims.getSubject();
            String roleStr = claims.get("role", String.class);
            Object userIdObj = claims.get("userId");
            Object tokenVersionObj = claims.get("tokenVersion");

            Long userId = (userIdObj instanceof Number) ? ((Number) userIdObj).longValue() : null;
            Integer tokenVersion = (tokenVersionObj instanceof Number) ? ((Number) tokenVersionObj).intValue() : null;

            if (userId != null && roleStr != null && tokenVersion != null) {
                UserSessionCache.UserSessionState sessionState = userSessionCache.getSessionState(userId);
                if (sessionState != null
                        && sessionState.tokenVersion() == tokenVersion
                        && "ACTIVE".equalsIgnoreCase(sessionState.accountStatus())) {

                    Role role = Role.valueOf(roleStr);
                    SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role.name());

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(email, null, Collections.singletonList(authority));
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    request.setAttribute("authenticatedUserId", userId);
                    request.setAttribute("authenticatedRole", role);

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private String parseJwt(HttpServletRequest request) {
        String headerAuth = request.getHeader("Authorization");
        if (StringUtils.hasText(headerAuth) && headerAuth.startsWith("Bearer ")) {
            return headerAuth.substring(7);
        }
        return null;
    }
}
