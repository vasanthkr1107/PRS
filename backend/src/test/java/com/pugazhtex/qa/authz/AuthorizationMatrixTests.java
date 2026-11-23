package com.pugazhtex.qa.authz;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class AuthorizationMatrixTests extends BaseQaTest {

    @Test
    void testVisitorBlockedFromMemberApis() throws Exception {
        mockMvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/wishlist")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/orders/my")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/enquiries/my")).andExpect(status().isUnauthorized());
    }

    @Test
    void testVisitorBlockedFromAdminApis() throws Exception {
        mockMvc.perform(get("/api/admin/orders")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/dashboard/statistics")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/customers")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/enquiries")).andExpect(status().isUnauthorized());
    }

    @Test
    void testMemberBlockedFromAdminProducts() throws Exception {
        TestMemberSession member = registerFreshMember("authz003");
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hack Saree\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/admin/products/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    void testMemberBlockedFromAdminCategories() throws Exception {
        TestMemberSession member = registerFreshMember("authz004");
        mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"hack\",\"label\":\"Hack\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/admin/categories/silk")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    void testMemberBlockedFromAdminOrders() throws Exception {
        TestMemberSession member = registerFreshMember("authz005");
        mockMvc.perform(get("/api/admin/orders")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/orders/1/status")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testMemberBlockedFromDashboardStats() throws Exception {
        TestMemberSession member = registerFreshMember("authz006");
        mockMvc.perform(get("/api/admin/dashboard/statistics")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/customers")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    void testMemberBlockedFromAdminEnquiries() throws Exception {
        TestMemberSession member = registerFreshMember("authz007");
        mockMvc.perform(get("/api/admin/enquiries")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/enquiries/1/reply")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Spoofed admin reply\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testIdorOrderAccess() throws Exception {
        TestMemberSession memberA = registerFreshMember("idorOrdA");
        TestMemberSession memberB = registerFreshMember("idorOrdB");

        // Member A adds item & places order
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + memberA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", "silk-pugazh-royal-blue", "quantity", 1))))
                .andExpect(status().isOk());

        MvcResult orderRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + memberA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deliveryType", "SHOWROOM_PICKUP",
                                "customerName", "Member A",
                                "customerPhone", memberA.phone(),
                                "customerEmail", memberA.email()
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        Long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("id").asLong();

        // Member A can access own order
        mockMvc.perform(get("/api/orders/" + orderId)
                        .header("Authorization", "Bearer " + memberA.token()))
                .andExpect(status().isOk());

        // Member B must receive 403 Forbidden (IDOR blocked)
        mockMvc.perform(get("/api/orders/" + orderId)
                        .header("Authorization", "Bearer " + memberB.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    void testIdorEnquiryAccess() throws Exception {
        TestMemberSession memberA = registerFreshMember("idorEnqA");
        TestMemberSession memberB = registerFreshMember("idorEnqB");

        MvcResult enqRes = mockMvc.perform(post("/api/enquiries")
                        .header("Authorization", "Bearer " + memberA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "silk-pugazh-royal-blue",
                                "message", "Private bridal enquiry from Member A"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        Long enquiryId = objectMapper.readTree(enqRes.getResponse().getContentAsString()).get("id").asLong();

        // Member B cannot read or post messages to Member A's enquiry
        mockMvc.perform(get("/api/enquiries/" + enquiryId)
                        .header("Authorization", "Bearer " + memberB.token()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/enquiries/" + enquiryId + "/messages")
                        .header("Authorization", "Bearer " + memberB.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Intrusion attempt"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void testIdorCartIsolation() throws Exception {
        TestMemberSession memberA = registerFreshMember("idorCartA");
        TestMemberSession memberB = registerFreshMember("idorCartB");

        MvcResult cartRes = mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + memberA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", "silk-pugazh-royal-blue", "quantity", 1))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode items = objectMapper.readTree(cartRes.getResponse().getContentAsString()).get("items");
        Long cartItemId = items.get(0).get("id").asLong();

        // Member B's cart is empty and cannot delete Member A's item
        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + memberB.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(0));

        mockMvc.perform(delete("/api/cart/items/" + cartItemId)
                        .header("Authorization", "Bearer " + memberB.token()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testIdorWishlistIsolation() throws Exception {
        TestMemberSession memberA = registerFreshMember("idorWishA");
        TestMemberSession memberB = registerFreshMember("idorWishB");

        mockMvc.perform(post("/api/wishlist/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + memberA.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/wishlist/check/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + memberA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inWishlist").value(true));

        mockMvc.perform(get("/api/wishlist/check/silk-pugazh-royal-blue")
                        .header("Authorization", "Bearer " + memberB.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inWishlist").value(false));
    }

    @Test
    void testQaEndpointsAuthorization() throws Exception {
        // Visitor -> 401
        mockMvc.perform(get("/api/admin/qa/summary")).andExpect(status().isUnauthorized());

        // Member -> 403
        TestMemberSession member = registerFreshMember("authzQa");
        mockMvc.perform(get("/api/admin/qa/summary")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());

        // Admin -> 200
        String adminToken = loginAsAdmin();
        mockMvc.perform(get("/api/admin/qa/summary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}
