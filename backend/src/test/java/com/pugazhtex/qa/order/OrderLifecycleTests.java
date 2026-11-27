package com.pugazhtex.qa.order;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.model.Product;
import com.pugazhtex.qa.BaseQaTest;
import com.pugazhtex.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class OrderLifecycleTests extends BaseQaTest {

    @Autowired
    private ProductRepository productRepository;

    private Product createTempProduct(int stock, BigDecimal price) {
        String id = "qa-saree-" + UUID.randomUUID().toString().substring(0, 8);
        Product template = productRepository.findById("silk-pugazh-royal-blue").orElseThrow();
        Product p = new Product();
        p.setId(id);
        p.setName("QA Test Saree " + id);
        p.setCategory(template.getCategory());
        p.setPrice(price);
        p.setImage("/images/test.jpg");
        p.setStockQuantity(stock);
        p.setInStock(stock > 0);
        return productRepository.save(p);
    }

    private Long placeOrderForMember(TestMemberSession member, String productId, int qty) throws Exception {
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", productId, "quantity", qty))))
                .andExpect(status().isOk());

        MvcResult res = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deliveryType", "SHOWROOM_PICKUP",
                                "customerName", "QA Order Customer",
                                "customerPhone", member.phone(),
                                "customerEmail", member.email(),
                                "shippingAddress", "Chinthamaniyur, Salem"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void testOrderCreationRollback() throws Exception {
        Product p = createTempProduct(2, new BigDecimal("10000.00"));
        TestMemberSession member = registerFreshMember("ord001");

        // Add 2 to cart
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", p.getId(), "quantity", 2))))
                .andExpect(status().isOk());

        // Simulate stock dropping to 1 before checkout
        p.setStockQuantity(1);
        productRepository.save(p);

        // Order must fail with 409 Conflict and stock must remain 1 (rolled back)
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deliveryType", "SHOWROOM_PICKUP",
                                "customerName", "Rollback Tester",
                                "customerPhone", member.phone()
                        ))))
                .andExpect(status().isConflict());

        Product reloaded = productRepository.findById(p.getId()).orElseThrow();
        assertThat(reloaded.getStockQuantity()).isEqualTo(1);
    }

    @Test
    void testServerSidePriceVerification() throws Exception {
        Product p = createTempProduct(5, new BigDecimal("12500.00"));
        TestMemberSession member = registerFreshMember("ord002");

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", p.getId(), "quantity", 2))))
                .andExpect(status().isOk());

        // Client attempts to inject fake totalAmount=1.00 — backend must ignore and compute from DB price
        MvcResult res = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deliveryType", "SHOWROOM_PICKUP",
                                "customerName", "Price Tester",
                                "customerPhone", member.phone(),
                                "totalAmount", 1.00
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        assertThat(new BigDecimal(json.get("subtotal").asText())).isEqualByComparingTo("25000.00");
        assertThat(new BigDecimal(json.get("totalAmount").asText())).isEqualByComparingTo("25000.00");
    }

    @Test
    void testStockDecrementOnOrder() throws Exception {
        Product p = createTempProduct(3, new BigDecimal("9500.00"));
        TestMemberSession member = registerFreshMember("ord003");
        String adminToken = loginAsAdmin();

        Long orderId = placeOrderForMember(member, p.getId(), 3);
        Product afterOrder = productRepository.findById(p.getId()).orElseThrow();
        assertThat(afterOrder.getStockQuantity()).isEqualTo(0);
        assertThat(afterOrder.getInStock()).isFalse();

        // Cancelling the order must restore stock back to 3 and inStock=true!
        mockMvc.perform(put("/api/admin/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        Product afterCancel = productRepository.findById(p.getId()).orElseThrow();
        assertThat(afterCancel.getStockQuantity()).isEqualTo(3);
        assertThat(afterCancel.getInStock()).isTrue();
    }

    @Test
    void testOrderEmptyCartRejection() throws Exception {
        TestMemberSession member = registerFreshMember("ord004");
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deliveryType", "SHOWROOM_PICKUP",
                                "customerName", "Empty Cart Tester",
                                "customerPhone", member.phone()
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testValidStatusProgression() throws Exception {
        Product p = createTempProduct(5, new BigDecimal("11000.00"));
        TestMemberSession member = registerFreshMember("ord005");
        String adminToken = loginAsAdmin();
        Long orderId = placeOrderForMember(member, p.getId(), 1);

        List<String> validChain = List.of("CONFIRMED", "PROCESSING", "READY_FOR_PICKUP", "SHIPPED", "DELIVERED");
        for (String nextStatus : validChain) {
            mockMvc.perform(put("/api/admin/orders/" + orderId + "/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", nextStatus))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(nextStatus));
        }
    }

    @Test
    void testInvalidStatusTransitionsRejected() throws Exception {
        Product p = createTempProduct(5, new BigDecimal("11000.00"));
        TestMemberSession member = registerFreshMember("ord006");
        String adminToken = loginAsAdmin();
        Long orderId = placeOrderForMember(member, p.getId(), 1);

        // Skipping from PENDING directly to PROCESSING / SHIPPED / DELIVERED must fail with 400
        for (String illegal : List.of("PROCESSING", "READY_FOR_PICKUP", "SHIPPED", "DELIVERED")) {
            mockMvc.perform(put("/api/admin/orders/" + orderId + "/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", illegal))))
                    .andExpect(status().isBadRequest());
        }

        // Advance PENDING -> CONFIRMED, then try backward transition CONFIRMED -> PENDING
        mockMvc.perform(put("/api/admin/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CONFIRMED"))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/admin/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PENDING"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testTerminalStateLocking() throws Exception {
        Product p = createTempProduct(5, new BigDecimal("11000.00"));
        TestMemberSession member = registerFreshMember("ord007");
        String adminToken = loginAsAdmin();

        // 1. Cancel an order and verify it cannot move to any other status
        Long cancelledOrderId = placeOrderForMember(member, p.getId(), 1);
        mockMvc.perform(put("/api/admin/orders/" + cancelledOrderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/admin/orders/" + cancelledOrderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CONFIRMED"))))
                .andExpect(status().isBadRequest());

        // 2. Deliver an order and verify it cannot be cancelled or reverted
        Long deliveredOrderId = placeOrderForMember(member, p.getId(), 1);
        for (String step : List.of("CONFIRMED", "PROCESSING", "READY_FOR_PICKUP", "SHIPPED", "DELIVERED")) {
            mockMvc.perform(put("/api/admin/orders/" + deliveredOrderId + "/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", step))))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(put("/api/admin/orders/" + deliveredOrderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testConcurrentStatusUpdateLock() throws Exception {
        Product p = createTempProduct(5, new BigDecimal("11000.00"));
        TestMemberSession member = registerFreshMember("ord008");
        String adminToken = loginAsAdmin();
        Long orderId = placeOrderForMember(member, p.getId(), 1);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        Callable<Integer> taskConfirm = () -> {
            ready.countDown();
            go.await(5, TimeUnit.SECONDS);
            return mockMvc.perform(put("/api/admin/orders/" + orderId + "/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", "CONFIRMED"))))
                    .andReturn().getResponse().getStatus();
        };

        Callable<Integer> taskCancel = () -> {
            ready.countDown();
            go.await(5, TimeUnit.SECONDS);
            return mockMvc.perform(put("/api/admin/orders/" + orderId + "/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                    .andReturn().getResponse().getStatus();
        };

        Future<Integer> f1 = pool.submit(taskConfirm);
        Future<Integer> f2 = pool.submit(taskCancel);
        ready.await(5, TimeUnit.SECONDS);
        go.countDown();

        int s1 = f1.get(15, TimeUnit.SECONDS);
        int s2 = f2.get(15, TimeUnit.SECONDS);
        pool.shutdownNow();

        // Pessimistic lock serializes the transactions cleanly without 500 errors
        assertThat(List.of(s1, s2)).allSatisfy(code -> assertThat(code).isIn(200, 400));
    }
}
