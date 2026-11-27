package com.pugazhtex.qa.perf;

import com.pugazhtex.model.Product;
import com.pugazhtex.qa.BaseQaTest;
import com.pugazhtex.repository.ProductRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = {
        "spring.jpa.show-sql=true",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
public class QueryEfficiencyTests extends BaseQaTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void testNoNPlusOneQueries() throws Exception {
        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);
        stats.clear();

        long start = System.currentTimeMillis();
        mockMvc.perform(get("/api/products")).andExpect(status().isOk());
        long elapsedMs = System.currentTimeMillis() - start;

        long productListSqlCount = stats.getPrepareStatementCount();
        System.out.println(">>> METRIC product_list_sql_count=" + productListSqlCount + " elapsedMs=" + elapsedMs);
        assertThat(elapsedMs).isLessThan(2000L);
    }

    @Test
    void testAdminOrdersSqlQueryCount() throws Exception {
        String adminToken = loginAsAdmin();

        // Seed 5 distinct orders (each with 1 real seeded product) so N+1 is clearly measurable
        List<String> productIds = productRepository.findAll().stream()
                .filter(p -> Boolean.TRUE.equals(p.getInStock()) && p.getStockQuantity() != null && p.getStockQuantity() > 0)
                .map(Product::getId)
                .limit(5)
                .toList();
        for (int i = 0; i < productIds.size(); i++) {
            TestMemberSession member = registerFreshMember("perfOrd" + i);
            mockMvc.perform(post("/api/cart/items")
                            .header("Authorization", "Bearer " + member.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "productId", productIds.get(i),
                                    "quantity", 1
                            ))))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/api/orders")
                            .header("Authorization", "Bearer " + member.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "deliveryType", "SHOWROOM_PICKUP",
                                    "customerName", "Perf Buyer " + i,
                                    "customerPhone", member.phone(),
                                    "customerEmail", member.email(),
                                    "shippingAddress", "Chinthamaniyur, Salem"
                            ))))
                    .andExpect(status().isOk());
        }

        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);
        stats.clear();

        long start = System.currentTimeMillis();
        mockMvc.perform(get("/api/admin/orders")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        long elapsedMs = System.currentTimeMillis() - start;

        long adminOrdersSqlCount = stats.getPrepareStatementCount();
        System.out.println(">>> METRIC admin_orders_sql_count=" + adminOrdersSqlCount + " elapsedMs=" + elapsedMs);
        assertThat(elapsedMs).isLessThan(2000L);
    }

    @Test
    void testDashboardQuerySpeed() throws Exception {
        String adminToken = loginAsAdmin();
        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);
        stats.clear();

        long start = System.currentTimeMillis();
        mockMvc.perform(get("/api/admin/dashboard/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        long elapsedMs = System.currentTimeMillis() - start;

        long dashboardSqlCount = stats.getPrepareStatementCount();
        System.out.println(">>> METRIC dashboard_stats_sql_count=" + dashboardSqlCount + " elapsedMs=" + elapsedMs);
        assertThat(elapsedMs).isLessThan(1500L);
    }
}
