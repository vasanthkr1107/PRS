package com.pugazhtex.qa.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end automated tests for Admin Product Local Image Upload:
 * JPG, PNG, WEBP, multiple images, max-5 limit, primary selection,
 * edit preservation, image removal, validation, and role authorization.
 */
public class ProductImageUploadTests extends BaseQaTest {

    private static final byte[] VALID_JPEG = new byte[] {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
            0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01
    };

    private static final byte[] VALID_PNG = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    private static final byte[] VALID_WEBP = new byte[] {
            'R', 'I', 'F', 'F', 0x24, 0x00, 0x00, 0x00,
            'W', 'E', 'B', 'P', 'V', 'P', '8', ' '
    };

    private String createTempProduct(String adminToken) throws Exception {
        String id = "qa-img-saree-" + UUID.randomUUID().toString().substring(0, 8);
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "id", id,
                                "name", "Upload Test Kanchipuram Silk",
                                "categoryId", "silk",
                                "price", 15999.00,
                                "stockQuantity", 5
                        ))))
                .andExpect(status().isOk());
        return id;
    }

    @Test
    void testUploadJpgPngWebpMultipleAndSetPrimaryAndEditAndDelete() throws Exception {
        String adminToken = loginAsAdmin();
        String productId = createTempProduct(adminToken);

        MockMultipartFile jpg = new MockMultipartFile("files", "saree-front.jpg", "image/jpeg", VALID_JPEG);
        MockMultipartFile png = new MockMultipartFile("files", "saree-pallu.png", "image/png", VALID_PNG);
        MockMultipartFile webp = new MockMultipartFile("files", "saree-border.webp", "image/webp", VALID_WEBP);

        // 1. Upload JPG, PNG, WEBP in one multi-image batch (set index 1 PNG as primary)
        MvcResult uploadRes = mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(jpg)
                        .file(png)
                        .file(webp)
                        .param("primaryIndex", "1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andReturn();

        JsonNode uploadedImages = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        // Ordered primary-first -> index 0 should be the PNG with isPrimary=true
        assertThat(uploadedImages.get(0).get("isPrimary").asBoolean()).isTrue();
        assertThat(uploadedImages.get(0).get("contentType").asText()).isEqualTo("image/png");
        String pngUrl = uploadedImages.get(0).get("imageUrl").asText();
        Long webpId = uploadedImages.get(2).get("id").asLong();
        String webpUrl = uploadedImages.get(2).get("imageUrl").asText();

        // 2. Verify GET /api/products/{id} returns primary image & full 3-image gallery
        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.image").value(pngUrl))
                .andExpect(jsonPath("$.gallery.length()").value(3))
                .andExpect(jsonPath("$.images.length()").value(3));

        // 3. Verify uploaded image serves cleanly over HTTP with nosniff header
        mockMvc.perform(get(pngUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        // 4. Switch primary image to WEBP
        mockMvc.perform(put("/api/admin/products/" + productId + "/images/" + webpId + "/primary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(webpId))
                .andExpect(jsonPath("$[0].isPrimary").value(true));

        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.image").value(webpUrl));

        // 5. Edit product details WITHOUT sending image -> all 3 uploaded images remain intact!
        mockMvc.perform(put("/api/admin/products/" + productId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Updated Upload Test Saree",
                                "categoryId", "silk",
                                "price", 16499.00,
                                "stockQuantity", 7
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Upload Test Saree"))
                .andExpect(jsonPath("$.image").value(webpUrl))
                .andExpect(jsonPath("$.images.length()").value(3));

        // 6. Enforce max 5 images limit: add 2 more (total 5 succeeds), then 6th fails!
        MockMultipartFile extra4 = new MockMultipartFile("files", "saree-4.jpg", "image/jpeg", VALID_JPEG);
        MockMultipartFile extra5 = new MockMultipartFile("files", "saree-5.jpg", "image/jpeg", VALID_JPEG);
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(extra4)
                        .file(extra5)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));

        MockMultipartFile extra6 = new MockMultipartFile("files", "saree-6.jpg", "image/jpeg", VALID_JPEG);
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(extra6)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("Maximum 5")));

        // 7. Delete current primary image -> remaining 4 images preserved and a new primary promoted
        mockMvc.perform(delete("/api/admin/products/" + productId + "/images/" + webpId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].isPrimary").value(true));

        // 8. Public GET /api/products/{id}/images reflects 4 images
        mockMvc.perform(get("/api/products/" + productId + "/images"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    void testInvalidFormatOversizedSpoofedExtensionAndUnauthorizedRejected() throws Exception {
        String adminToken = loginAsAdmin();
        String productId = createTempProduct(adminToken);

        // 1. Unsupported format (.svg / .exe) rejected
        MockMultipartFile svgFile = new MockMultipartFile("files", "evil.svg", "image/svg+xml", "<svg></svg>".getBytes());
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(svgFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // 2. Oversized image (> 5 MB) rejected with 413
        byte[] oversized = new byte[(5 * 1024 * 1024) + 256];
        System.arraycopy(VALID_PNG, 0, oversized, 0, VALID_PNG.length);
        MockMultipartFile bigPng = new MockMultipartFile("files", "huge.png", "image/png", oversized);
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(bigPng)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isPayloadTooLarge());

        // 3. Misleading extension (executable/script bytes masquerading as .jpg) rejected
        MockMultipartFile fakeJpg = new MockMultipartFile("files", "malware.jpg", "image/jpeg", "#!/bin/sh\nrm -rf /".getBytes());
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(fakeJpg)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // 4. Empty file rejected
        MockMultipartFile emptyFile = new MockMultipartFile("files", "empty.jpg", "image/jpeg", new byte[0]);
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(emptyFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // 5. Unauthorized visitor (401) & member (403) cannot upload or delete product images
        MockMultipartFile validFile = new MockMultipartFile("files", "valid.jpg", "image/jpeg", VALID_JPEG);
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images").file(validFile))
                .andExpect(status().isUnauthorized());

        TestMemberSession member = registerFreshMember("imgAuthz");
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(validFile)
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/admin/products/" + productId + "/images/1")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());
    }
}
