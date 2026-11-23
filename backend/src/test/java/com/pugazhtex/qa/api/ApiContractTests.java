package com.pugazhtex.qa.api;

import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ApiContractTests extends BaseQaTest {

    @Test
    void testMethodNotAllowed() throws Exception {
        mockMvc.perform(post("/api/products"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void testContentTypeValidation() throws Exception {
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text body"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void testEmptyBodyHandling() throws Exception {
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testResponseSchemaCompliance() throws Exception {
        mockMvc.perform(get("/api/products/silk-pugazh-royal-blue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.name").isString())
                .andExpect(jsonPath("$.price").isNumber())
                .andExpect(jsonPath("$.stockQuantity").isNumber())
                .andExpect(jsonPath("$.inStock").isBoolean());
    }

    @Test
    void testEndpointResponseTimeBaseline() throws Exception {
        long start = System.currentTimeMillis();
        mockMvc.perform(get("/api/categories")).andExpect(status().isOk());
        long duration = System.currentTimeMillis() - start;
        assertThat(duration).isLessThan(1000L);
    }
}
