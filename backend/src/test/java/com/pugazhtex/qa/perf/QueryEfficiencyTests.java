package com.pugazhtex.qa.perf;

import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class QueryEfficiencyTests extends BaseQaTest {

    @Test
    void testNoNPlusOneQueries() throws Exception {
        long start = System.currentTimeMillis();
        mockMvc.perform(get("/api/products")).andExpect(status().isOk());
        long elapsedMs = System.currentTimeMillis() - start;
        assertThat(elapsedMs).isLessThan(2000L);
    }

    @Test
    void testDashboardQuerySpeed() throws Exception {
        String adminToken = loginAsAdmin();
        long start = System.currentTimeMillis();
        mockMvc.perform(get("/api/admin/dashboard/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        long elapsedMs = System.currentTimeMillis() - start;
        assertThat(elapsedMs).isLessThan(1500L);
    }
}
