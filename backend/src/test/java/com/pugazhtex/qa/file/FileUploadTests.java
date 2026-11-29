package com.pugazhtex.qa.file;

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
import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class FileUploadTests extends BaseQaTest {

    private static byte[] createImageBytes(String format) throws Exception {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(40, 80, 140));
        g.fillRect(0, 0, 32, 32);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

    private String createTempProduct(String adminToken) throws Exception {
        String id = "qa-file-" + UUID.randomUUID().toString().substring(0, 8);
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "id", id,
                                "name", "File Upload Security Test Saree",
                                "categoryId", "silk",
                                "price", 12000.00,
                                "stockQuantity", 5
                        ))))
                .andExpect(status().isOk());
        return id;
    }

    @Test
    void testDuplicateLegacyUploadEndpointRemovedAndProductUploadWorks() throws Exception {
        String adminToken = loginAsAdmin();
        byte[] jpegBytes = createImageBytes("jpeg");
        MockMultipartFile legacyFile = new MockMultipartFile("file", "kanchipuram.jpg", "image/jpeg", jpegBytes);

        // Legacy duplicate /api/admin/files/upload controller must be removed (404)
        mockMvc.perform(multipart("/api/admin/files/upload")
                        .file(legacyFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        // Consolidated ProductImageService endpoint works and outputs re-encoded .jpg
        String productId = createTempProduct(adminToken);
        MockMultipartFile file = new MockMultipartFile("files", "kanchipuram.jpg", "image/jpeg", jpegBytes);
        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].imageUrl").value(org.hamcrest.Matchers.startsWith("/uploads/products/")))
                .andExpect(jsonPath("$[0].fileName").value(org.hamcrest.Matchers.endsWith(".jpg")));
    }

    @Test
    void testMagicBytesValidation() throws Exception {
        String adminToken = loginAsAdmin();
        String productId = createTempProduct(adminToken);
        MockMultipartFile fakePng = new MockMultipartFile(
                "files",
                "malicious.png",
                "image/png",
                "<script>alert(1)</script>".getBytes()
        );

        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(fakePng)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsStringIgnoringCase("spoofed")));
    }

    @Test
    void testFileSizeLimit() throws Exception {
        String adminToken = loginAsAdmin();
        String productId = createTempProduct(adminToken);
        byte[] pngBytes = createImageBytes("png");
        byte[] oversized = new byte[(5 * 1024 * 1024) + 128];
        System.arraycopy(pngBytes, 0, oversized, 0, Math.min(pngBytes.length, oversized.length));

        MockMultipartFile bigFile = new MockMultipartFile("files", "huge.png", "image/png", oversized);

        mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(bigFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isPayloadTooLarge());
    }

    @Test
    void testFilenameSanitization() throws Exception {
        String adminToken = loginAsAdmin();
        String productId = createTempProduct(adminToken);
        MockMultipartFile traversal = new MockMultipartFile("files", "../../evil.png", "image/png", createImageBytes("png"));

        MvcResult res = mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(traversal)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        String savedName = json.get(0).get("fileName").asText();
        assertThat(savedName).doesNotContain("..");
        assertThat(savedName).doesNotContain("/");
        assertThat(savedName).doesNotContain("evil");
        assertThat(savedName).endsWith(".jpg");
    }

    @Test
    void testUnauthorizedUploadBlocked() throws Exception {
        MockMultipartFile file = new MockMultipartFile("files", "saree.png", "image/png", createImageBytes("png"));

        // Visitor -> 401
        mockMvc.perform(multipart("/api/admin/products/silk-pugazh-royal-blue/images").file(file))
                .andExpect(status().isUnauthorized());

        // Member -> 403
        TestMemberSession member = registerFreshMember("file005");
        mockMvc.perform(multipart("/api/admin/products/silk-pugazh-royal-blue/images")
                        .file(file)
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    void testImageServingHeaders() throws Exception {
        String adminToken = loginAsAdmin();
        String productId = createTempProduct(adminToken);
        MockMultipartFile file = new MockMultipartFile("files", "serve-test.png", "image/png", createImageBytes("png"));

        MvcResult uploadRes = mockMvc.perform(multipart("/api/admin/products/" + productId + "/images")
                        .file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        String url = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).get(0).get("imageUrl").asText();

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void testProfilePictureUploadAndRemovalForMemberAndAdmin() throws Exception {
        MockMultipartFile validAvatar = new MockMultipartFile("file", "avatar.png", "image/png", createImageBytes("png"));

        // Anonymous upload blocked (401)
        mockMvc.perform(multipart("/api/auth/me/avatar").file(validAvatar))
                .andExpect(status().isUnauthorized());

        // Member can upload, fetch via /api/auth/me, serve via /uploads/avatars/..., and remove
        TestMemberSession member = registerFreshMember("avatar01");
        MvcResult memberUp = mockMvc.perform(multipart("/api/auth/me/avatar")
                        .file(validAvatar)
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImage").value(org.hamcrest.Matchers.startsWith("/uploads/avatars/")))
                .andReturn();
        String memberAvatarUrl = objectMapper.readTree(memberUp.getResponse().getContentAsString()).get("profileImage").asText();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImage").value(memberAvatarUrl));

        mockMvc.perform(get(memberAvatarUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        // Spoofed file rejected (400)
        MockMultipartFile spoofed = new MockMultipartFile("file", "bad.png", "image/png", "not-an-image".getBytes());
        mockMvc.perform(multipart("/api/auth/me/avatar")
                        .file(spoofed)
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/auth/me/avatar").header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImage").doesNotExist());

        // Admin can also upload & remove their own profile picture
        String adminToken = loginAsAdmin();
        MockMultipartFile adminAvatar = new MockMultipartFile("file", "admin.jpg", "image/jpeg", createImageBytes("jpeg"));
        MvcResult adminUp = mockMvc.perform(multipart("/api/auth/me/avatar")
                        .file(adminAvatar)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImage").value(org.hamcrest.Matchers.startsWith("/uploads/avatars/")))
                .andReturn();
        String adminAvatarUrl = objectMapper.readTree(adminUp.getResponse().getContentAsString()).get("profileImage").asText();

        mockMvc.perform(get(adminAvatarUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        mockMvc.perform(delete("/api/auth/me/avatar").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImage").doesNotExist());
    }
}
