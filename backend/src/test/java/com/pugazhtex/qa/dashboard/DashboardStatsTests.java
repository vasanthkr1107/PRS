package com.pugazhtex.qa.dashboard;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.model.EnquiryStatus;
import com.pugazhtex.model.OrderStatus;
import com.pugazhtex.model.Role;
import com.pugazhtex.qa.BaseQaTest;
import com.pugazhtex.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class DashboardStatsTests extends BaseQaTest {

    @Autowired private UserRepository userRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private EnquiryRepository enquiryRepository;

    @Test
    void testStatsMatchSqlCounts() throws Exception {
        String adminToken = loginAsAdmin();
        MvcResult res = mockMvc.perform(get("/api/admin/dashboard/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        assertThat(json.get("totalMembers").asLong()).isEqualTo(userRepository.countByRole(Role.MEMBER));
        assertThat(json.get("totalProducts").asLong()).isEqualTo(productRepository.count());
        assertThat(json.get("totalCategories").asLong()).isEqualTo(categoryRepository.count());
        assertThat(json.get("totalOrders").asLong()).isEqualTo(orderRepository.count());
        assertThat(json.get("totalEnquiries").asLong()).isEqualTo(enquiryRepository.count());
    }

    @Test
    void testOrderStatusBreakdown() throws Exception {
        String adminToken = loginAsAdmin();
        MvcResult res = mockMvc.perform(get("/api/admin/dashboard/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        assertThat(json.get("pendingOrders").asLong()).isEqualTo(orderRepository.countByStatus(OrderStatus.PENDING));
        assertThat(json.get("confirmedOrders").asLong()).isEqualTo(orderRepository.countByStatus(OrderStatus.CONFIRMED));
        assertThat(json.get("completedOrders").asLong()).isEqualTo(orderRepository.countByStatus(OrderStatus.DELIVERED));
        assertThat(json.get("cancelledOrders").asLong()).isEqualTo(orderRepository.countByStatus(OrderStatus.CANCELLED));
    }

    @Test
    void testUnansweredEnquiriesCount() throws Exception {
        String adminToken = loginAsAdmin();
        long expected = enquiryRepository.countByStatus(EnquiryStatus.NEW);

        MvcResult res = mockMvc.perform(get("/api/admin/dashboard/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        assertThat(json.get("unansweredEnquiries").asLong()).isEqualTo(expected);
    }

    @Test
    void testRevenueExcludesCancelledOrders() throws Exception {
        String adminToken = loginAsAdmin();
        TestMemberSession member = registerFreshMember("dash004");

        // Record revenue before placing order
        MvcResult beforeRes = mockMvc.perform(get("/api/admin/dashboard/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal revenueBefore = new BigDecimal(objectMapper.readTree(beforeRes.getResponse().getContentAsString()).get("totalRevenue").asText());

        // Place order & cancel it
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", "silk-pugazh-royal-blue", "quantity", 1))))
                .andExpect(status().isOk());

        MvcResult ordRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deliveryType", "SHOWROOM_PICKUP",
                                "customerName", "Cancel Revenue Tester",
                                "customerPhone", member.phone()
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Long orderId = objectMapper.readTree(ordRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/admin/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                .andExpect(status().isOk());

        // Revenue after cancel must equal revenue before
        MvcResult afterRes = mockMvc.perform(get("/api/admin/dashboard/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal revenueAfter = new BigDecimal(objectMapper.readTree(afterRes.getResponse().getContentAsString()).get("totalRevenue").asText());
        assertThat(revenueAfter).isEqualByComparingTo(revenueBefore);
    }
}
