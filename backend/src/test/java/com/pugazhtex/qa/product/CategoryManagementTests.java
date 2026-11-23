package com.pugazhtex.qa.product;

import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class CategoryManagementTests extends BaseQaTest {

    @Test
    void testCategoryCrud() throws Exception {
        String adminToken = loginAsAdmin();
        String catId = "qacat" + UUID.randomUUID().toString().substring(0, 6);

        // Create
        mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "id", catId,
                                "label", "QA Organza Edit",
                                "description", "Lightweight festive organza",
                                "displayOrder", 99
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(catId));

        // Read
        mockMvc.perform(get("/api/categories/" + catId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("QA Organza Edit"));

        // Update
        mockMvc.perform(put("/api/admin/categories/" + catId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "id", catId,
                                "label", "QA Organza Royale",
                                "description", "Updated description",
                                "displayOrder", 100
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("QA Organza Royale"));

        // Delete
        mockMvc.perform(delete("/api/admin/categories/" + catId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Missing category now returns clean 404
        mockMvc.perform(get("/api/categories/" + catId))
                .andExpect(status().isNotFound());
    }

    @Test
    void testDeleteCategoryWithProductsBlocked() throws Exception {
        String adminToken = loginAsAdmin();
        // 'silk' category has linked sarees in DB — deletion must fail (FK violation / 4xx/5xx blocked, never silently deletes)
        mockMvc.perform(delete("/api/admin/categories/silk")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().is5xxServerError());

        // Verify 'silk' still exists intact
        mockMvc.perform(get("/api/categories/silk"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("silk"));
    }
}
