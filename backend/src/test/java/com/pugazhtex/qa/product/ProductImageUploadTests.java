package com.pugazhtex.qa.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end automated tests for Admin Product Local Image Upload:
 * real ImageIO decoding, re-encoding to compressed JPEG (max 1600px),
 * EXIF/polyglot stripping, max-5 limit, primary selection, edit preservation,
 * image removal, validation, and role authorization.
 */
public class ProductImageUploadTests extends BaseQaTest {

    private static byte[] createImageBytes(String format, int width, int height) throws Exception {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(128, 24, 48));
        g.fillRect(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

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
    void testUploadReencodeResizeMultipleAndSetPrimaryAndEditAndDelete() throws Exception {
        String adminToken = loginAsAdmin();
        String productId = createTempProduct(adminToken);

        byte[] validJpeg = createImageBytes("jpeg", 60, 60);
        byte[] validPng = createImageBytes("png", 1800, 900); // > 1600px: must be downscaled to 1600x800
        // Append polyglot script bytes after JPEG EOI to verify ImageIO re-encoding strips trailing payloads
        byte[] polyglotBytes = new byte[validJpeg.length + 32];
        System.arraycopy(validJpeg, 0, polyglotBytes, 0, validJpeg.length);
        byte[] payload = "<script>alert('xss')</script>".getBytes(StandardCharsets.UTF_8);
        System.arraycopy(payload, 0, polyglotBytes, validJpeg.length, payload.length);

        MockMultipartFile jpg = new MockMultipartFile("files", "saree-front.jpg", "image/jpeg", polyglotBytes);
        MockMultipartFile png = new MockMultipartFile("files", "saree-pallu.png", "image/png", validPng);
        MockMultipartFile jpg2 = new MockMultipartFile("files", "saree-border.jpeg", "image/jpeg", validJpeg);

        // 1. Upload multiple images in one batch (set index 1 PNG as primary)
        MvcResult uploadRes = mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(jpg)
                        .file(png)
                        .file(jpg2)
                        .param("primaryIndex", "1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andReturn();

        JsonNode uploadedImages = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        // Ordered primary-first -> index 0 should be the re-encoded JPEG from the 1800x900 PNG
        assertThat(uploadedImages.get(0).get("isPrimary").asBoolean()).isTrue();
        assertThat(uploadedImages.get(0).get("contentType").asText()).isEqualTo("image/jpeg");
        String primaryUrl = uploadedImages.get(0).get("imageUrl").asText();
        String polyglotSavedUrl = uploadedImages.get(1).get("imageUrl").asText();
        Long thirdId = uploadedImages.get(2).get("id").asLong();
        String thirdUrl = uploadedImages.get(2).get("imageUrl").asText();

        // 2. Verify GET /api/products/{id} returns primary image & full 3-image gallery
        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.image").value(primaryUrl))
                .andExpect(jsonPath("$.gallery.length()").value(3))
                .andExpect(jsonPath("$.images.length()").value(3));

        // 3. Verify resized primary image serves cleanly over HTTP with nosniff header and <= 1600px dimensions
        MvcResult servedPrimary = mockMvc.perform(get(primaryUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andReturn();
        BufferedImage decodedPrimary = ImageIO.read(new ByteArrayInputStream(servedPrimary.getResponse().getContentAsByteArray()));
        assertThat(decodedPrimary).isNotNull();
        assertThat(decodedPrimary.getWidth()).isEqualTo(1600);
        assertThat(decodedPrimary.getHeight()).isEqualTo(800);

        // Verify polyglot payload was completely stripped by ImageIO re-encoding
        MvcResult servedPolyglot = mockMvc.perform(get(polyglotSavedUrl))
                .andExpect(status().isOk())
                .andReturn();
        String servedRawText = new String(servedPolyglot.getResponse().getContentAsByteArray(), StandardCharsets.ISO_8859_1);
        assertThat(servedRawText).doesNotContain("<script>");

        // 4. Switch primary image to third image
        mockMvc.perform(put("/api/admin/products/" + productId + "/images/" + thirdId + "/primary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(thirdId))
                .andExpect(jsonPath("$[0].isPrimary").value(true));

        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.image").value(thirdUrl));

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
                .andExpect(jsonPath("$.image").value(thirdUrl))
                .andExpect(jsonPath("$.images.length()").value(3));

        // 6. Enforce max 5 images limit: add 2 more (total 5 succeeds), then 6th fails!
        MockMultipartFile extra4 = new MockMultipartFile("files", "saree-4.jpg", "image/jpeg", validJpeg);
        MockMultipartFile extra5 = new MockMultipartFile("files", "saree-5.jpg", "image/jpeg", validJpeg);
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(extra4)
                        .file(extra5)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));

        MockMultipartFile extra6 = new MockMultipartFile("files", "saree-6.jpg", "image/jpeg", validJpeg);
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(extra6)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("Maximum 5")));

        // 7. Delete current primary image -> remaining 4 images preserved and a new primary promoted
        mockMvc.perform(delete("/api/admin/products/" + productId + "/images/" + thirdId)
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
        byte[] validJpeg = createImageBytes("jpeg", 32, 32);
        byte[] validPng = createImageBytes("png", 32, 32);

        // 1. Unsupported format (.svg) rejected
        MockMultipartFile svgFile = new MockMultipartFile("files", "evil.svg", "image/svg+xml", "<svg></svg>".getBytes());
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(svgFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // 2. Oversized image (> 5 MB) rejected with 413
        byte[] oversized = new byte[(5 * 1024 * 1024) + 256];
        System.arraycopy(validPng, 0, oversized, 0, Math.min(validPng.length, oversized.length));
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
        MockMultipartFile validFile = new MockMultipartFile("files", "valid.jpg", "image/jpeg", validJpeg);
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
