package com.pugazhtex.qa.security;

import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class SecurityPayloadTests extends BaseQaTest {

    @Test
    void testSqlInjectionParameters() throws Exception {
        // Parameterized JPA query must safely handle SQLi payloads without error or data leak
        mockMvc.perform(get("/api/products").param("category", "' OR '1'='1"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "emailOrPhone", "admin' OR '1'='1' -- ",
                                "password", "anything"
                        ))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testXssSanitization() throws Exception {
        TestMemberSession member = registerFreshMember("sec002");
        String xssPayload = "<script>alert('xss')</script>Pure silk query";

        MvcResult res = mockMvc.perform(post("/api/enquiries")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "silk-pugazh-royal-blue",
                                "message", xssPayload
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        // API must serve JSON with application/json Content-Type and X-Content-Type-Options: nosniff
        assertThat(res.getResponse().getContentType()).contains("application/json");
        assertThat(res.getResponse().getHeader("X-Content-Type-Options")).isEqualToIgnoringCase("nosniff");
    }

    @Test
    void testPathTraversal() throws Exception {
        // Spring Security StrictHttpFirewall blocks encoded path traversal with 400 Bad Request, or controller returns 404
        mockMvc.perform(get("/api/products/..%2F..%2Fetc%2Fpasswd"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void testErrorLeakage() throws Exception {
        MvcResult res = mockMvc.perform(get("/api/products/nonexistent-saree-id-xyz"))
                .andExpect(status().isNotFound())
                .andReturn();

        String body = res.getResponse().getContentAsString();
        assertThat(body).doesNotContain("java.lang.");
        assertThat(body).doesNotContain("org.hibernate.");
        assertThat(body).doesNotContain("Exception:");
    }
}
