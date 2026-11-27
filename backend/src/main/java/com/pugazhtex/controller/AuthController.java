package com.pugazhtex.controller;

import com.pugazhtex.dto.AuthDto.*;
import com.pugazhtex.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/member/signup")
    public ResponseEntity<AuthResponse> signupMember(@Valid @RequestBody MemberSignupRequest req) {
        return ResponseEntity.ok(authService.signupMember(req));
    }

    @PostMapping("/member/login")
    public ResponseEntity<AuthResponse> loginMember(@Valid @RequestBody MemberLoginRequest req) {
        return ResponseEntity.ok(authService.loginMember(req));
    }

    @PostMapping("/admin/login")
    public ResponseEntity<AuthResponse> loginAdmin(@Valid @RequestBody AdminLoginRequest req) {
        return ResponseEntity.ok(authService.loginAdmin(req));
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> getCurrentUser(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(authService.getCurrentUser(userId));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        String msg = authService.requestForgotPassword(req);
        return ResponseEntity.ok(Collections.singletonMap("message", msg));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
        return ResponseEntity.ok(Collections.singletonMap("message", "Password has been reset successfully. Please log in with your new password."));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            HttpServletRequest request,
            @Valid @RequestBody ChangePasswordRequest req) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            return ResponseEntity.status(401).build();
        }
        authService.changePassword(userId, req);
        return ResponseEntity.ok(Collections.singletonMap("message", "Password changed successfully"));
    }

    @PostMapping("/logout-all")
    public ResponseEntity<Map<String, String>> logoutAll(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            return ResponseEntity.status(401).build();
        }
        authService.logoutAll(userId);
        return ResponseEntity.ok(Collections.singletonMap("message", "All active sessions have been revoked"));
    }
}
