package com.pugazhtex.qa.file;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class FileUploadTests extends BaseQaTest {

    // Minimal valid PNG header bytes: 89 50 4E 47 0D 0A 1A 0A + IHDR stub
    private static final byte[] VALID_PNG_BYTES = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    // Minimal valid JPEG header bytes: FF D8 FF E0
    private static final byte[] VALID_JPEG_BYTES = new byte[] {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
            0x00, 0x10, 0x4A, 0x46, 0x49, 0x46
    };

    @Test
    void testMultipartEndpoint() throws Exception {
        String adminToken = loginAsAdmin();
        MockMultipartFile file = new MockMultipartFile("file", "kanchipuram.jpg", "image/jpeg", VALID_JPEG_BYTES);

        mockMvc.perform(multipart("/api/admin/files/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(org.hamcrest.Matchers.startsWith("/uploads/")))
                .andExpect(jsonPath("$.fileName").value(org.hamcrest.Matchers.endsWith(".jpg")));
    }

    @Test
    void testMagicBytesValidation() throws Exception {
        String adminToken = loginAsAdmin();
        // Executable/script content masquerading as .png with image/png Content-Type
        MockMultipartFile fakePng = new MockMultipartFile(
                "file",
                "malicious.png",
                "image/png",
                "<script>alert(1)</script>".getBytes()
        );

        mockMvc.perform(multipart("/api/admin/files/upload")
                        .file(fakePng)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsStringIgnoringCase("magic bytes")));
    }

    @Test
    void testFileSizeLimit() throws Exception {
        String adminToken = loginAsAdmin();
        byte[] oversized = new byte[(5 * 1024 * 1024) + 128]; // > 5 MB
        System.arraycopy(VALID_PNG_BYTES, 0, oversized, 0, VALID_PNG_BYTES.length);

        MockMultipartFile bigFile = new MockMultipartFile("file", "huge.png", "image/png", oversized);

        mockMvc.perform(multipart("/api/admin/files/upload")
                        .file(bigFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isPayloadTooLarge());
    }

    @Test
    void testFilenameSanitization() throws Exception {
        String adminToken = loginAsAdmin();
        // Path traversal filename -> stripped or rejected safely; UUID filename returned
        MockMultipartFile traversal = new MockMultipartFile("file", "../../evil.png", "image/png", VALID_PNG_BYTES);

        MvcResult res = mockMvc.perform(multipart("/api/admin/files/upload")
                        .file(traversal)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        String savedName = json.get("fileName").asText();
        assertThat(savedName).doesNotContain("..");
        assertThat(savedName).doesNotContain("/");
        assertThat(savedName).doesNotContain("evil");
    }

    @Test
    void testUnauthorizedUploadBlocked() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "saree.png", "image/png", VALID_PNG_BYTES);

        // Visitor -> 401
        mockMvc.perform(multipart("/api/admin/files/upload").file(file))
                .andExpect(status().isUnauthorized());

        // Member -> 403
        TestMemberSession member = registerFreshMember("file005");
        mockMvc.perform(multipart("/api/admin/files/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    void testImageServingHeaders() throws Exception {
        String adminToken = loginAsAdmin();
        MockMultipartFile file = new MockMultipartFile("file", "serve-test.png", "image/png", VALID_PNG_BYTES);

        MvcResult uploadRes = mockMvc.perform(multipart("/api/admin/files/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        String url = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).get("url").asText();

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
