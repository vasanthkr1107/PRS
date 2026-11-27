package com.pugazhtex.qa.product;

import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ProductCatalogTests extends BaseQaTest {

    @Test
    void testGetAllProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").isNotEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.totalPages").isNumber());
    }

    @Test
    void testFilterByCategory() throws Exception {
        mockMvc.perform(get("/api/products").param("category", "silk"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].categoryId").value("silk"));
    }

    @Test
    void testGetValidProductById() throws Exception {
        mockMvc.perform(get("/api/products/silk-pugazh-royal-blue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("silk-pugazh-royal-blue"))
                .andExpect(jsonPath("$.name").isNotEmpty());
    }

    @Test
    void testGetInvalidProductId() throws Exception {
        mockMvc.perform(get("/api/products/non-existent-saree-id-404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void testAdminCreateProduct() throws Exception {
        String adminToken = loginAsAdmin();
        String id = "qa-prod-create-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> body = Map.of(
                "id", id,
                "name", "QA Bridal Kanchipuram Silk",
                "categoryId", "silk",
                "price", 18500.00,
                "image", "/images/qa-saree.jpg",
                "stockQuantity", 7
        );
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.price").value(18500.00));
    }

    @Test
    void testAdminProductValidation() throws Exception {
        String adminToken = loginAsAdmin();
        Map<String, Object> badBody = Map.of(
                "name", "",
                "categoryId", "silk",
                "price", -500.00,
                "image", ""
        );
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badBody)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testAdminUpdateProduct() throws Exception {
        String adminToken = loginAsAdmin();
        String id = "qa-prod-upd-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> createBody = Map.of(
                "id", id,
                "name", "Initial Saree Name",
                "categoryId", "silk",
                "price", 15000.00,
                "image", "/images/qa-saree.jpg",
                "stockQuantity", 4
        );
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isOk());

        Map<String, Object> updateBody = Map.of(
                "name", "Updated Heritage Silk Name",
                "categoryId", "silk",
                "price", 16500.00,
                "image", "/images/qa-saree-v2.jpg",
                "stockQuantity", 9
        );
        mockMvc.perform(put("/api/admin/products/" + id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Heritage Silk Name"))
                .andExpect(jsonPath("$.stockQuantity").value(9));
    }

    @Test
    void testAdminDeleteProduct() throws Exception {
        String adminToken = loginAsAdmin();
        String id = "qa-prod-del-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> createBody = Map.of(
                "id", id,
                "name", "Saree To Delete",
                "categoryId", "silk",
                "price", 12000.00,
                "image", "/images/qa-del.jpg",
                "stockQuantity", 2
        );
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/admin/products/" + id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/products/" + id))
                .andExpect(status().isNotFound());
    }
}
