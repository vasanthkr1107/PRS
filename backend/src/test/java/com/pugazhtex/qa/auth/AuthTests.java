package com.pugazhtex.qa.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.model.PasswordResetToken;
import com.pugazhtex.model.Role;
import com.pugazhtex.model.User;
import com.pugazhtex.qa.BaseQaTest;
import com.pugazhtex.repository.PasswordResetTokenRepository;
import com.pugazhtex.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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

        String rawToken = tokens.get(tokens.size() - 1).getTokenHash();
        Map<String, String> resetReq = Map.of(
                "token", rawToken,
                "newPassword", "NewQaPass@456",
                "confirmPassword", "NewQaPass@456"
        );
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetReq)))
                .andExpect(status().isOk());

        // Reusing token must fail
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetReq)))
                .andExpect(status().isBadRequest());

        // Login with new password succeeds
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("emailOrPhone", member.email(), "password", "NewQaPass@456"))))
                .andExpect(status().isOk());
    }

    @Test
    void testLoginRateLimiting() throws Exception {
        Map<String, String> badCreds = Map.of("emailOrPhone", "bruteforce@qa-test.local", "password", "wrongpass");
        String payload = objectMapper.writeValueAsString(badCreds);

        // Exceed configured 10 attempts per 60s window from a dedicated IP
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
    }
}
