package com.pugazhtex.qa.wishlist;

import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class WishlistTests extends BaseQaTest {

    @Test
    void testAddToWishlist() throws Exception {
        TestMemberSession member = registerFreshMember("wish001");
        mockMvc.perform(post("/api/wishlist/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/wishlist")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("silk-pugazh-royal-blue"));
    }

    @Test
    void testDuplicateWishlistPrevention() throws Exception {
        TestMemberSession member = registerFreshMember("wish002");
        mockMvc.perform(post("/api/wishlist/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());

        // Adding twice should be idempotent and keep length == 1
        mockMvc.perform(post("/api/wishlist/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/wishlist")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void testCheckWishlistStatus() throws Exception {
        TestMemberSession member = registerFreshMember("wish003");
        mockMvc.perform(get("/api/wishlist/check/silk-pugazh-emerald-mango")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inWishlist").value(false));

        mockMvc.perform(post("/api/wishlist/silk-pugazh-emerald-mango")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/wishlist/check/silk-pugazh-emerald-mango")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inWishlist").value(true));
    }

    @Test
    void testRemoveFromWishlist() throws Exception {
        TestMemberSession member = registerFreshMember("wish004");
        mockMvc.perform(post("/api/wishlist/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/wishlist/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/wishlist/check/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inWishlist").value(false));
    }
}
