package com.pugazhtex.qa.cart;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class CartServiceTests extends BaseQaTest {

    @Test
    void testAddToCartAndIncrement() throws Exception {
        TestMemberSession member = registerFreshMember("cart001");
        Map<String, Object> req = Map.of("productId", "silk-pugazh-royal-blue", "quantity", 1);

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(1));

        // Adding same item increments quantity to 2
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(2));
    }

    @Test
    void testStockLimitEnforcement() throws Exception {
        TestMemberSession member = registerFreshMember("cart002");
        Map<String, Object> req = Map.of("productId", "silk-pugazh-royal-blue", "quantity", 999);

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testRemoveCartItem() throws Exception {
        TestMemberSession member = registerFreshMember("cart003");
        MvcResult addRes = mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", "silk-pugazh-royal-blue", "quantity", 1))))
                .andExpect(status().isOk())
                .andReturn();

        Long itemId = objectMapper.readTree(addRes.getResponse().getContentAsString())
                .get("items").get(0).get("id").asLong();

        mockMvc.perform(delete("/api/cart/items/" + itemId)
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(0));
    }

    @Test
    void testUpdateQtyZeroRemovesItem() throws Exception {
        TestMemberSession member = registerFreshMember("cart004");
        MvcResult addRes = mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", "silk-pugazh-royal-blue", "quantity", 2))))
                .andExpect(status().isOk())
                .andReturn();

        Long itemId = objectMapper.readTree(addRes.getResponse().getContentAsString())
                .get("items").get(0).get("id").asLong();

        mockMvc.perform(put("/api/cart/items/" + itemId)
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(0));
    }

    @Test
    void testClearCart() throws Exception {
        TestMemberSession member = registerFreshMember("cart005");
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", "silk-pugazh-royal-blue", "quantity", 1))))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/cart")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(0));
    }

    @Test
    void testCartPersistence() throws Exception {
        TestMemberSession member = registerFreshMember("cart006");
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", "silk-pugazh-emerald-mango", "quantity", 2))))
                .andExpect(status().isOk());

        // Re-login with fresh JWT and confirm cart persisted in MySQL
        MvcResult loginRes = mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("emailOrPhone", member.email(), "password", member.password()))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode loginJson = objectMapper.readTree(loginRes.getResponse().getContentAsString());
        String freshToken = loginJson.get("token").asText();

        mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(2))
                .andExpect(jsonPath("$.items[0].productId").value("silk-pugazh-emerald-mango"));
    }
}
