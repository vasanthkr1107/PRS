package com.pugazhtex.qa.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.config.JwtUtils;
import com.pugazhtex.model.PasswordResetToken;
import com.pugazhtex.model.Product;
import com.pugazhtex.model.User;
import com.pugazhtex.qa.BaseQaTest;
import com.pugazhtex.repository.PasswordResetTokenRepository;
import com.pugazhtex.repository.ProductRepository;
import com.pugazhtex.repository.UserRepository;
import com.pugazhtex.service.AuthService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ConcurrencyAndSessionTests extends BaseQaTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository resetTokenRepository;

    @Autowired
    private JwtUtils jwtUtils;

    private Product createTempProduct(int stock, BigDecimal price) {
        String id = "qa-conc-" + UUID.randomUUID().toString().substring(0, 8);
        Product template = productRepository.findById("silk-pugazh-royal-blue").orElseThrow();
        Product p = new Product();
        p.setId(id);
        p.setName("Concurrent Saree " + id);
        p.setCategory(template.getCategory());
        p.setPrice(price);
        p.setImage("/images/test.jpg");
        p.setStockQuantity(stock);
        p.setInStock(stock > 0);
        return productRepository.save(p);
    }

    @Test
    void testTenConcurrentOrdersOnStockOneOnlyOneSucceeds() throws Exception {
        Product product = createTempProduct(1, new BigDecimal("15000.00"));
        int threads = 10;

        // Register 10 distinct members and add 1 unit of the product to each member's cart
        List<TestMemberSession> members = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            TestMemberSession m = registerFreshMember("conc" + i);
            mockMvc.perform(post("/api/cart/items")
                            .header("Authorization", "Bearer " + m.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "productId", product.getId(),
                                    "quantity", 1
                            ))))
                    .andExpect(status().isOk());
            members.add(m);
        }

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<MvcResult>> futures = new ArrayList<>();

        for (TestMemberSession member : members) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await(10, TimeUnit.SECONDS);
                return mockMvc.perform(post("/api/orders")
                                .header("Authorization", "Bearer " + member.token())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                        "deliveryType", "SHOWROOM_PICKUP",
                                        "customerName", "Concurrent Buyer",
                                        "customerPhone", member.phone(),
                                        "customerEmail", member.email(),
                                        "shippingAddress", "Chinthamaniyur, Salem"
                                ))))
                        .andReturn();
            }));
        }

        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        go.countDown();

        int successCount = 0;
        int conflictCount = 0;
        for (Future<MvcResult> f : futures) {
            MvcResult res = f.get(30, TimeUnit.SECONDS);
            int status = res.getResponse().getStatus();
            if (status == 200) {
                successCount++;
            } else if (status == 409) {
                conflictCount++;
                assertThat(res.getResponse().getContentAsString())
                        .contains(product.getName() + " is out of stock");
            } else {
                throw new AssertionError("Unexpected HTTP status during concurrent checkout: " + status
                        + " body=" + res.getResponse().getContentAsString());
            }
        }
        pool.shutdownNow();

        assertThat(successCount).isEqualTo(1);
        assertThat(conflictCount).isEqualTo(9);

        Product reloaded = productRepository.findById(product.getId()).orElseThrow();
        assertThat(reloaded.getStockQuantity()).isEqualTo(0);
        assertThat(reloaded.getInStock()).isFalse();
    }

    @Test
    void testJwtExpiryAndRevocationAcrossAllEvents() throws Exception {
        // 1. Verify expiry durations: Member = 8h, Admin = 2h
        TestMemberSession member = registerFreshMember("rev001");
        String adminToken = loginAsAdmin();

        Claims memberClaims = jwtUtils.getClaims(member.token());
        long memberTtlMs = memberClaims.getExpiration().getTime() - memberClaims.getIssuedAt().getTime();
        assertThat(memberTtlMs).isEqualTo(8L * 60 * 60 * 1000);
        assertThat(jwtUtils.getTokenVersionFromToken(member.token())).isEqualTo(0);

        Claims adminClaims = jwtUtils.getClaims(adminToken);
        long adminTtlMs = adminClaims.getExpiration().getTime() - adminClaims.getIssuedAt().getTime();
        assertThat(adminTtlMs).isEqualTo(2L * 60 * 60 * 1000);

        // 2. Logout-all immediately revokes active JWT
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout-all").header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isUnauthorized());

        // 3. Re-login gets fresh token (tokenVersion=1), then change-password revokes it
        MvcResult loginRes = mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "emailOrPhone", member.email(),
                                "password", member.password()
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String tokenAfterLogout = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();
        assertThat(jwtUtils.getTokenVersionFromToken(tokenAfterLogout)).isEqualTo(1);

        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + tokenAfterLogout)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", member.password(),
                                "newPassword", "NewSecurePass99",
                                "confirmPassword", "NewSecurePass99"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenAfterLogout))
                .andExpect(status().isUnauthorized());

        // 4. Password reset revokes active JWT
        MvcResult loginRes2 = mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "emailOrPhone", member.email(),
                                "password", "NewSecurePass99"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String tokenBeforeReset = objectMapper.readTree(loginRes2.getResponse().getContentAsString()).get("token").asText();

        User dbUser = userRepository.findById(member.id()).orElseThrow();
        String rawResetToken = "reset-revoke-" + UUID.randomUUID();
        resetTokenRepository.save(new PasswordResetToken(
                dbUser,
                AuthService.sha256Hex(rawResetToken),
                LocalDateTime.now().plusMinutes(30)
        ));

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", rawResetToken,
                                "newPassword", "ResetSecurePass88",
                                "confirmPassword", "ResetSecurePass88"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenBeforeReset))
                .andExpect(status().isUnauthorized());

        // 5. Admin deactivating a user immediately revokes their active JWT
        MvcResult loginRes3 = mockMvc.perform(post("/api/auth/member/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "emailOrPhone", member.email(),
                                "password", "ResetSecurePass88"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String tokenBeforeDeactivate = objectMapper.readTree(loginRes3.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(put("/api/admin/customers/" + member.id() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "INACTIVE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("INACTIVE"));

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenBeforeDeactivate))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testDtoValidationAndCartAccessDenied() throws Exception {
        TestMemberSession memberA = registerFreshMember("valA");
        TestMemberSession memberB = registerFreshMember("valB");
        String adminToken = loginAsAdmin();

        // Password validation: <8 chars or missing letter/number rejected
        mockMvc.perform(post("/api/auth/member/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Weak Password",
                                "email", "weakpw." + UUID.randomUUID().toString().substring(0, 6) + "@qa-test.local",
                                "phone", "9123450001",
                                "password", "onlyletters",
                                "confirmPassword", "onlyletters"
                        ))))
                .andExpect(status().isBadRequest());

        // CartDto @Max(10) validation
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + memberA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "silk-pugazh-royal-blue",
                                "quantity", 11
                        ))))
                .andExpect(status().isBadRequest());

        // OrderDto validation: bad deliveryType, invalid email, >500 shippingAddress, >1000 notes
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + memberA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deliveryType", "DRONE_DROP",
                                "customerName", "Bad Order",
                                "customerPhone", memberA.phone(),
                                "customerEmail", "not-an-email",
                                "shippingAddress", "A".repeat(501),
                                "orderNotes", "N".repeat(1001)
                        ))))
                .andExpect(status().isBadRequest());

        // ProductDto validation: negative stockQuantity / negative discountPrice
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Negative Stock Saree",
                                "categoryId", "silk",
                                "price", 1000,
                                "discountPrice", -10,
                                "stockQuantity", -5
                        ))))
                .andExpect(status().isBadRequest());

        // CartService: modifying/deleting another user's cart item returns 403 Forbidden
        MvcResult addRes = mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + memberA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "silk-pugazh-royal-blue",
                                "quantity", 1
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Long itemId = objectMapper.readTree(addRes.getResponse().getContentAsString())
                .get("items").get(0).get("id").asLong();

        mockMvc.perform(put("/api/cart/items/" + itemId)
                        .header("Authorization", "Bearer " + memberB.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 2))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/cart/items/" + itemId)
                        .header("Authorization", "Bearer " + memberB.token()))
                .andExpect(status().isForbidden());
    }
}
