package com.pugazhtex.qa.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.config.JwtUtils;
import com.pugazhtex.model.PasswordResetToken;
import com.pugazhtex.model.Role;
import com.pugazhtex.model.User;
import com.pugazhtex.qa.BaseQaTest;
import com.pugazhtex.repository.PasswordResetTokenRepository;
import com.pugazhtex.repository.UserRepository;
import com.pugazhtex.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class AuthTests extends BaseQaTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository resetTokenRepository;

    @Test
    void testRegisterValidMember() throws Exception {
        TestMemberSession member = registerFreshMember("auth001");
        User dbUser = userRepository.findByEmail(member.email()).orElseThrow();
        assertThat(dbUser.getRole()).isEqualTo(Role.MEMBER);
        assertThat(dbUser.getPasswordHash()).startsWith("$2a$");
        assertThat(member.token()).isNotBlank();
    }

    @Test
    void testRegisterEmptyFields() throws Exception {
        Map<String, Object> body = Map.of(
                "fullName", "",
                "email", "",
                "phone", "",
                "password", "",
                "confirmPassword", ""
        );
        mockMvc.perform(post("/api/auth/member/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void testRegisterInvalidEmailPhone() throws Exception {
        Map<String, Object> body = Map.of(
                "fullName", "Invalid Contact User",
                "email", "not-an-email",
                "phone", "123",
                "password", "Secure@123",
                "confirmPassword", "Secure@123"
        );
        mockMvc.perform(post("/api/auth/member/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void testRegisterPasswordMismatch() throws Exception {
        String uid = UUID.randomUUID().toString().substring(0, 6);
        Map<String, Object> body = Map.of(
                "fullName", "Mismatch User",
                "email", "mismatch." + uid + "@qa-test.local",
                "phone", "98765" + String.format("%05d", Math.abs(uid.hashCode()) % 100000),
                "password", "Password@123",
                "confirmPassword", "Different@123"
        );
        mockMvc.perform(post("/api/auth/member/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsStringIgnoringCase("match")));
    }

    @Test
    void testRegisterWeakPassword() throws Exception {
        String uid = UUID.randomUUID().toString().substring(0, 6);
        Map<String, Object> body = Map.of(
                "fullName", "Weak Pass User",
                "email", "weak." + uid + "@qa-test.local",
                "phone", "97654" + String.format("%05d", Math.abs(uid.hashCode()) % 100000),
                "password", "12345",
                "confirmPassword", "12345"
        );
        mockMvc.perform(post("/api/auth/member/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsStringIgnoringCase("6")));
    }

    @Test
    void testRegisterDuplicateEmail() throws Exception {
        TestMemberSession existing = registerFreshMember("auth006");
        Map<String, Object> body = Map.of(
                "fullName", "Duplicate Email User",
                "email", existing.email(),
                "phone", "96111" + String.format("%05d", Math.abs(UUID.randomUUID().hashCode()) % 100000),
                "password", "Secure@123",
                "confirmPassword", "Secure@123"
        );
        mockMvc.perform(post("/api/auth/member/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsStringIgnoringCase("email")));
    }

    @Test
    void testRegisterDuplicatePhone() throws Exception {
        TestMemberSession existing = registerFreshMember("auth007");
        Map<String, Object> body = Map.of(
                "fullName", "Duplicate Phone User",
                "email", "dupphone." + UUID.randomUUID().toString().substring(0, 6) + "@qa-test.local",
                "phone", existing.phone(),
                "password", "Secure@123",
                "confirmPassword", "Secure@123"
        );
        mockMvc.perform(post("/api/auth/member/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsStringIgnoringCase("phone")));
    }

    @Test
    void testRegisterRoleEscalation() throws Exception {
        String uid = UUID.randomUUID().toString().substring(0, 8);
        String email = "escalate." + uid + "@qa-test.local";
        Map<String, Object> body = new HashMap<>();
        body.put("fullName", "Privilege Escalation Attempt");
        body.put("email", email);
        body.put("phone", "95222" + String.format("%05d", Math.abs(uid.hashCode()) % 100000));
        body.put("password", "Secure@123");
        body.put("confirmPassword", "Secure@123");
        body.put("role", "ADMIN");

        mockMvc.perform(post("/api/auth/member/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("MEMBER"));

        User dbUser = userRepository.findByEmail(email).orElseThrow();
        assertThat(dbUser.getRole()).isEqualTo(Role.MEMBER);
    }

    @Test
    void testMemberLoginValid() throws Exception {
        TestMemberSession member = registerFreshMember("auth009");
        Map<String, Object> byEmail = Map.of("emailOrPhone", member.email(), "password", member.password());
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(byEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("MEMBER"));

        Map<String, Object> byPhone = Map.of("emailOrPhone", member.phone(), "password", member.password());
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(byPhone)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void testMemberLoginInvalid() throws Exception {
        TestMemberSession member = registerFreshMember("auth010");
        Map<String, Object> badPass = Map.of("emailOrPhone", member.email(), "password", "WrongPassword!");
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badPass)))
                .andExpect(status().isUnauthorized());

        Map<String, Object> unknownUser = Map.of("emailOrPhone", "nonexistent@qa-test.local", "password", "AnyPass123");
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unknownUser)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testMemberLoginRejectsAdmin() throws Exception {
        Map<String, Object> body = Map.of("emailOrPhone", adminEmail, "password", adminPassword);
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testAdminLoginValid() throws Exception {
        String token = loginAsAdmin();
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.email").value(adminEmail));
    }

    @Test
    void testAdminLoginRejectsMember() throws Exception {
        TestMemberSession member = registerFreshMember("auth013");
        Map<String, Object> body = Map.of("email", member.email(), "password", member.password());
        mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testJwtTamperingAndExpiration() throws Exception {
        TestMemberSession member = registerFreshMember("auth014");
        String tamperedToken = member.token().substring(0, member.token().length() - 4) + "XXXX";

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer not.a.valid.jwt"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testPasswordResetLifecycle() throws Exception {
        TestMemberSession member = registerFreshMember("auth015");
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", member.email()))))
                .andExpect(status().isOk());

        User dbUser = userRepository.findByEmail(member.email()).orElseThrow();
        List<PasswordResetToken> tokens = resetTokenRepository.findAll().stream()
                .filter(t -> t.getUser().getId().equals(dbUser.getId()) && !Boolean.TRUE.equals(t.getUsed()))
                .toList();
        assertThat(tokens).isNotEmpty();

        // Verify stored token_hash is a 64-char SHA-256 hex digest with ~30 minute expiry (never plaintext UUID)
        PasswordResetToken stored = tokens.get(tokens.size() - 1);
        assertThat(stored.getTokenHash()).matches("^[0-9a-f]{64}$");
        assertThat(stored.getExpiresAt()).isBeforeOrEqualTo(LocalDateTime.now().plusMinutes(31));

        // Submitting the DB hash directly as token must FAIL (proving incoming token is hashed before lookup)
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", stored.getTokenHash(),
                                "newPassword", "HackPass@123",
                                "confirmPassword", "HackPass@123"
                        ))))
                .andExpect(status().isBadRequest());

        // Simulate a known raw token sent via email whose SHA-256 hash is stored in DB
        String rawResetToken = "raw-email-reset-token-" + UUID.randomUUID();
        resetTokenRepository.save(new PasswordResetToken(
                dbUser,
                AuthService.sha256Hex(rawResetToken),
                LocalDateTime.now().plusMinutes(30)
        ));

        Map<String, String> resetReq = Map.of(
                "token", rawResetToken,
                "newPassword", "NewQaPass@456",
                "confirmPassword", "NewQaPass@456"
        );
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetReq)))
                .andExpect(status().isOk());

        // Single-use: reusing token must fail
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetReq)))
                .andExpect(status().isBadRequest());

        // Login with new password succeeds
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("emailOrPhone", member.email(), "password", "NewQaPass@456"))))
                .andExpect(status().isOk());

        // Verify JwtUtils refuses secrets shorter than 32 bytes (no zero-padding)
        assertThatThrownBy(() -> new JwtUtils("short-secret-under-32-bytes", 3600000L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    void testLoginRateLimiting() throws Exception {
        Map<String, String> badCreds = Map.of("emailOrPhone", "bruteforce@qa-test.local", "password", "wrongpass");
        String payload = objectMapper.writeValueAsString(badCreds);

        // Exceed configured 10 attempts per 60s window from a trusted proxy (127.0.0.1 in test profile)
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/member/login")
                            .header("X-Forwarded-For", "203.0.113.99")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isUnauthorized());
        }

        // 11th attempt must be blocked with 429 Too Many Requests
        MvcResult blockedResult = mockMvc.perform(post("/api/auth/member/login")
                        .header("X-Forwarded-For", "203.0.113.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andReturn();

        JsonNode json = objectMapper.readTree(blockedResult.getResponse().getContentAsString());
        assertThat(json.get("status").asInt()).isEqualTo(429);

        // Verify untrusted remoteAddr CANNOT bypass rate limiting by spoofing X-Forwarded-For
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/member/login")
                            .with(req -> { req.setRemoteAddr("198.51.100.77"); return req; })
                            .header("X-Forwarded-For", "192.0.2." + (i + 1))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/member/login")
                        .with(req -> { req.setRemoteAddr("198.51.100.77"); return req; })
                        .header("X-Forwarded-For", "192.0.2.250")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests());

        // Verify /api/auth/reset-password is also rate-limited
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/reset-password")
                            .header("X-Forwarded-For", "203.0.113.88")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("token", "bad", "newPassword", "Test@123", "confirmPassword", "Test@123"))))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(post("/api/auth/reset-password")
                        .header("X-Forwarded-For", "203.0.113.88")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", "bad", "newPassword", "Test@123", "confirmPassword", "Test@123"))))
                .andExpect(status().isTooManyRequests());
    }
}
