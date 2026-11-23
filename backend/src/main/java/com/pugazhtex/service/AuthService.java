package com.pugazhtex.service;

import com.pugazhtex.config.JwtUtils;
import com.pugazhtex.dto.AuthDto.*;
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

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthService(
            UserRepository userRepository,
            CartRepository cartRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtUtils jwtUtils) {
        this.userRepository = userRepository;
        this.cartRepository = cartRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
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

        String token = jwtUtils.generateToken(savedUser.getId(), savedUser.getEmail(), savedUser.getRole());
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

        String token = jwtUtils.generateToken(user.getId(), user.getEmail(), user.getRole());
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

        String token = jwtUtils.generateToken(user.getId(), user.getEmail(), user.getRole());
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
            String token = UUID.randomUUID().toString();
            PasswordResetToken resetToken = new PasswordResetToken(
                    user,
                    token,
                    LocalDateTime.now().plusHours(1)
            );
            resetTokenRepository.save(resetToken);
        });

        // Always return generic confirmation to prevent email enumeration
        return "If your email address is registered with Pugazh Tex, you will receive password reset instructions shortly.";
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        PasswordResetToken resetToken = resetTokenRepository.findByTokenHash(req.getToken().trim())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired password reset token"));

        if (resetToken.getUsed() || resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Password reset token has expired or already been used");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        resetTokenRepository.save(resetToken);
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
        userRepository.save(user);
    }
}
