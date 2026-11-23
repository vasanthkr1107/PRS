package com.pugazhtex.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Admin-only secure image upload controller with strict MIME type, extension,
 * size limit (5MB), magic-byte signature validation, and UUID filename sanitization.
 */
@RestController
@RequestMapping("/api/admin/files")
public class FileUploadController {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L; // 5 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
    );

    private final Path uploadDir;

    public FileUploadController(@Value("${app.upload.dir:uploads}") String uploadDirStr) {
        this.uploadDir = Paths.get(uploadDirStr).toAbsolutePath().normalize();
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> uploadImage(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Map.of(
                    "status", HttpStatus.PAYLOAD_TOO_LARGE.value(),
                    "error", "File size exceeds maximum allowed limit of 5 MB"
            ));
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Invalid filename");
        }

        // Prevent path traversal characters in filename
        String cleanName = Paths.get(originalFilename).getFileName().toString();
        if (cleanName.contains("..") || cleanName.contains("/") || cleanName.contains("\\") || cleanName.contains("\0")) {
            throw new IllegalArgumentException("Invalid filename characters detected");
        }

        int dotIndex = cleanName.lastIndexOf('.');
        if (dotIndex < 1 || dotIndex == cleanName.length() - 1) {
            throw new IllegalArgumentException("File must have a valid image extension (.jpg, .jpeg, .png, .webp)");
        }
        String extension = cleanName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported file extension '." + extension + "'. Allowed: jpg, jpeg, png, webp");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Unsupported MIME type '" + contentType + "'. Only JPEG, PNG, and WebP images are allowed");
        }

        // Verify actual file magic bytes to prevent spoofed Content-Type / extension attacks
        byte[] header = new byte[12];
        int bytesRead;
        try (InputStream is = file.getInputStream()) {
            bytesRead = is.read(header);
        }
        if (bytesRead < 4 || !matchesMagicBytes(header, bytesRead, extension)) {
            throw new IllegalArgumentException("File content does not match declared image format (invalid magic bytes)");
        }

        Files.createDirectories(uploadDir);
        String safeFileName = UUID.randomUUID() + "." + extension;
        Path targetPath = uploadDir.resolve(safeFileName).normalize();
        if (!targetPath.startsWith(uploadDir)) {
            throw new IllegalArgumentException("Invalid upload destination path");
        }

        try (InputStream is = file.getInputStream()) {
            Files.copy(is, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }

        return ResponseEntity.ok(Map.of(
                "fileName", safeFileName,
                "url", "/uploads/" + safeFileName,
                "contentType", contentType,
                "size", file.getSize()
        ));
    }

    private boolean matchesMagicBytes(byte[] header, int len, String ext) {
        if ("jpg".equals(ext) || "jpeg".equals(ext)) {
            // JPEG: FF D8 FF
            return len >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
        }
        if ("png".equals(ext)) {
            // PNG: 89 50 4E 47 0D 0A 1A 0A
            return len >= 8
                    && (header[0] & 0xFF) == 0x89
                    && header[1] == 0x50
                    && header[2] == 0x4E
                    && header[3] == 0x47
                    && header[4] == 0x0D
                    && header[5] == 0x0A
                    && header[6] == 0x1A
                    && header[7] == 0x0A;
        }
        if ("webp".equals(ext)) {
            // WebP: RIFF....WEBP
            return len >= 12
                    && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
        }
        return false;
    }
}
