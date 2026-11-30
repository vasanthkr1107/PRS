package com.pugazhtex.service;

import com.pugazhtex.config.JwtUtils;
import com.pugazhtex.config.UserSessionCache;
import com.pugazhtex.dto.AuthDto.*;
import com.pugazhtex.exception.ResourceNotFoundException;
import com.pugazhtex.model.Cart;
import com.pugazhtex.model.PasswordResetToken;
import com.pugazhtex.model.Role;
import com.pugazhtex.model.User;
import com.pugazhtex.repository.CartRepository;
import com.pugazhtex.repository.PasswordResetTokenRepository;
import com.pugazhtex.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AuthService {

    private static final long RESET_TOKEN_EXPIRY_MINUTES = 30L;
    private final SecureRandom secureRandom = new SecureRandom();

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final UserSessionCache userSessionCache;
    private final EmailService emailService;

    public AuthService(
            UserRepository userRepository,
            CartRepository cartRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtUtils jwtUtils,
            UserSessionCache userSessionCache,
            EmailService emailService) {
        this.userRepository = userRepository;
        this.cartRepository = cartRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.userSessionCache = userSessionCache;
        this.emailService = emailService;
    }

    @Transactional
    public AuthResponse signupMember(MemberSignupRequest req) {
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        if (userRepository.existsByEmail(req.getEmail().trim().toLowerCase())) {
            throw new IllegalArgumentException("An account with this email address already exists");
        }

        if (userRepository.existsByPhone(req.getPhone().trim())) {
            throw new IllegalArgumentException("An account with this mobile phone number already exists");
        }

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setEmail(req.getEmail().trim().toLowerCase());
        user.setPhone(req.getPhone().trim());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        // CRITICAL: Public signup ALWAYS gets MEMBER role
        user.setRole(Role.MEMBER);
        user.setAccountStatus("ACTIVE");

        User savedUser = userRepository.save(user);

        // Initialize empty cart for member
        Cart cart = new Cart(savedUser);
        cartRepository.save(cart);

        String token = jwtUtils.generateToken(savedUser.getId(), savedUser.getEmail(), savedUser.getRole(), savedUser.getTokenVersion());
        return new AuthResponse(token, new UserDto(savedUser));
    }

    public AuthResponse loginMember(MemberLoginRequest req) {
        String identifier = req.getEmailOrPhone().trim();
        User user = userRepository.findByEmail(identifier.toLowerCase())
                .or(() -> userRepository.findByPhone(identifier))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        // Reject if user is an ADMIN attempting to login through Member Portal
        if (user.getRole() == Role.ADMIN) {
            throw new BadCredentialsException("Invalid credentials");
        }

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        if (!"ACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
            throw new BadCredentialsException("Your account is currently inactive. Please contact support.");
        }

        String token = jwtUtils.generateToken(user.getId(), user.getEmail(), user.getRole(), user.getTokenVersion());
        return new AuthResponse(token, new UserDto(user));
    }

    public AuthResponse loginAdmin(AdminLoginRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid administrator credentials"));

        // Reject if user is NOT an ADMIN
        if (user.getRole() != Role.ADMIN) {
            throw new BadCredentialsException("Invalid administrator credentials");
        }

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid administrator credentials");
        }

        if (!"ACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
            throw new BadCredentialsException("Administrator account is inactive");
        }

        String token = jwtUtils.generateToken(user.getId(), user.getEmail(), user.getRole(), user.getTokenVersion());
        return new AuthResponse(token, new UserDto(user));
    }

    public UserDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return new UserDto(user);
    }

    @Transactional
    public String requestForgotPassword(ForgotPasswordRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        userRepository.findByEmail(email).ifPresent(user -> {
            String rawToken = generateSecureResetToken();
            String tokenHash = sha256Hex(rawToken);
            PasswordResetToken resetToken = new PasswordResetToken(
                    user,
                    tokenHash,
                    LocalDateTime.now().plusMinutes(RESET_TOKEN_EXPIRY_MINUTES)
            );
            resetTokenRepository.save(resetToken);
            // Send raw single-use reset link out-of-band via SMTP (never persisted in DB or logged)
            emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), rawToken);
        });

        // Always return generic confirmation to prevent email enumeration
        return "If your email address is registered with Pugazh Tex, you will receive password reset instructions shortly.";
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        String incomingHash = sha256Hex(req.getToken().trim());
        PasswordResetToken resetToken = resetTokenRepository.findByTokenHash(incomingHash)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired password reset token"));

        if (Boolean.TRUE.equals(resetToken.getUsed()) || resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Password reset token has expired or already been used");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        user.incrementTokenVersion();
        userRepository.save(user);
        userSessionCache.evict(user.getId());

        resetToken.setUsed(true);
        resetTokenRepository.save(resetToken);
    }

    private String generateSecureResetToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256Hex(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("New passwords do not match");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        user.incrementTokenVersion();
        userRepository.save(user);
        userSessionCache.evict(user.getId());
    }

    @Transactional
    public void logoutAll(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "ID", userId));
        user.incrementTokenVersion();
        userRepository.save(user);
        userSessionCache.evict(user.getId());
    }

    @Transactional
    public UserDto updateUserAccountStatus(Long targetUserId, String status) {
        if (status == null || (!"ACTIVE".equalsIgnoreCase(status) && !"INACTIVE".equalsIgnoreCase(status) && !"SUSPENDED".equalsIgnoreCase(status))) {
            throw new IllegalArgumentException("Account status must be ACTIVE, INACTIVE, or SUSPENDED");
        }

        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "ID", targetUserId));

        if (user.getRole() == Role.ADMIN && !"ACTIVE".equalsIgnoreCase(status)) {
            throw new IllegalArgumentException("Cannot deactivate the administrator account");
        }

        String normalizedStatus = status.trim().toUpperCase();
        user.setAccountStatus(normalizedStatus);
        if (!"ACTIVE".equals(normalizedStatus)) {
            user.incrementTokenVersion();
        }
        User saved = userRepository.save(user);
        userSessionCache.evict(saved.getId());
        return new UserDto(saved);
    }
}
