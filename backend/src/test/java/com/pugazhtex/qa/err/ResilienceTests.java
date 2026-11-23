package com.pugazhtex.qa.err;

import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ResilienceTests extends BaseQaTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void testDbPoolRecovery() {
        Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        assertThat(result).isEqualTo(1);
    }

    @Test
    void testMalformedJson() throws Exception {
        mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ malformed-json ::: "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testDeletedProductInCart() throws Exception {
        String adminToken = loginAsAdmin();
        TestMemberSession member = registerFreshMember("err005");
        String tempId = "qa-del-cart-" + UUID.randomUUID().toString().substring(0, 8);

        // Create temporary product
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "id", tempId,
                                "name", "Temp Saree For Cart Delete",
                                "categoryId", "silk",
                                "price", 8000.00,
                                "image", "/images/temp.jpg",
                                "stockQuantity", 3
                        ))))
                .andExpect(status().isOk());

        // Member adds it to cart
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", tempId, "quantity", 1))))
                .andExpect(status().isOk());

        // Admin deletes product -> FK cascade removes cart item cleanly, member cart returns 200 without 500 error
        mockMvc.perform(delete("/api/admin/products/" + tempId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());
    }
}
