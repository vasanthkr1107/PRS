package com.pugazhtex.qa;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pugazhtex.config.AuthRateLimitFilter;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class BaseQaTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected Environment environment;

    @Autowired
    protected AuthRateLimitFilter authRateLimitFilter;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Value("${app.admin.email}")
    protected String adminEmail;

    @Value("${app.admin.initial-password}")
    protected String adminPassword;

    @BeforeEach
    void enforceProductionSafetyGuardAndResetRateLimits() {
        boolean isProdProfile = Arrays.stream(environment.getActiveProfiles())
                .anyMatch(p -> p.equalsIgnoreCase("prod") || p.equalsIgnoreCase("production"));
        if (isProdProfile) {
            throw new IllegalStateException("SAFETY GUARD ABORT: QA tests must NEVER run under 'prod' profile!");
        }
        if (datasourceUrl == null
                || datasourceUrl.contains("pugazhtex_db")
                || !datasourceUrl.contains("pugazhtex_test")) {
            throw new IllegalStateException("SAFETY GUARD ABORT: Datasource URL is not isolated 'pugazhtex_test': " + datasourceUrl);
        }
        authRateLimitFilter.clearBuckets();
    }

    protected String loginAsAdmin() throws Exception {
        Map<String, String> body = Map.of(
                "email", adminEmail,
                "password", adminPassword
        );
        MvcResult result = mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    protected record TestMemberSession(Long id, String email, String phone, String password, String token) {}

    protected TestMemberSession registerFreshMember(String prefix) throws Exception {
        String uid = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String email = prefix + "." + uid + "@qa-test.local";
        String phone = "9" + String.format("%09d", Math.abs((prefix + uid).hashCode()) % 1_000_000_000);
        String password = "QaPassword@123";

        Map<String, Object> body = Map.of(
                "fullName", "QA Member " + uid,
                "email", email,
                "phone", phone,
                "password", password,
                "confirmPassword", password,
                "acceptTerms", true
        );

        MvcResult result = mockMvc.perform(post("/api/auth/member/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return new TestMemberSession(
                json.get("user").get("id").asLong(),
                email,
                phone,
                password,
                json.get("token").asText()
        );
    }
}
