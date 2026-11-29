package com.pugazhtex.service;

import com.pugazhtex.dto.AuthDto.UserDto;
import com.pugazhtex.exception.ResourceNotFoundException;
import com.pugazhtex.model.User;
import com.pugazhtex.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Manages secure profile picture uploads and removal for both members and administrators.
 */
@Service
public class ProfileImageService {

    private static final Logger log = LoggerFactory.getLogger(ProfileImageService.class);
    private static final int MAX_AVATAR_DIMENSION_PX = 512;
    private static final String AVATAR_URL_PREFIX = "/uploads/avatars/";

    private final UserRepository userRepository;
    private final ProductImageService productImageService;
    private final Path uploadRootDir;

    public ProfileImageService(
            UserRepository userRepository,
            ProductImageService productImageService,
            @Value("${app.upload.dir:uploads}") String uploadDirStr) {
        this.userRepository = userRepository;
        this.productImageService = productImageService;
        this.uploadRootDir = Paths.get(uploadDirStr).toAbsolutePath().normalize();
    }

    @Transactional
    public UserDto uploadProfileImage(Long userId, MultipartFile file) throws IOException {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "ID", userId));

        // Reuse ProductImageService's strict validation & ImageIO re-encoding (strips EXIF/GPS & polyglots)
        byte[] jpegBytes = productImageService.validateAndReencodeToJpeg(file, MAX_AVATAR_DIMENSION_PX);

        Path avatarsDir = uploadRootDir.resolve("avatars").normalize();
        if (!avatarsDir.startsWith(uploadRootDir)) {
            throw new IllegalStateException("Invalid avatar storage configuration.");
        }
        Files.createDirectories(avatarsDir);

        String safeFileName = UUID.randomUUID() + ".jpg";
        Path targetPath = avatarsDir.resolve(safeFileName).normalize();
        if (!targetPath.startsWith(avatarsDir)) {
            throw new IllegalArgumentException("Invalid file destination.");
        }

        String previousUrl = user.getProfileImage();
        Files.write(targetPath, jpegBytes);
        try {
            user.setProfileImage(AVATAR_URL_PREFIX + safeFileName);
            User saved = userRepository.save(user);
            deleteOldAvatarQuietly(previousUrl);
            return new UserDto(saved);
        } catch (RuntimeException ex) {
            try { Files.deleteIfExists(targetPath); } catch (IOException ignored) {}
            throw ex;
        }
    }

    @Transactional
    public UserDto removeProfileImage(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "ID", userId));

        String previousUrl = user.getProfileImage();
        user.setProfileImage(null);
        User saved = userRepository.save(user);
        deleteOldAvatarQuietly(previousUrl);
        return new UserDto(saved);
    }

    private void deleteOldAvatarQuietly(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith(AVATAR_URL_PREFIX)) {
            return;
        }
        String relativeSubPath = imageUrl.substring("/uploads/".length());
        Path filePath = uploadRootDir.resolve(relativeSubPath).normalize();
        if (filePath.startsWith(uploadRootDir)) {
            try {
                Files.deleteIfExists(filePath);
            } catch (IOException ex) {
                log.warn("Could not remove previous avatar file {}", relativeSubPath, ex);
            }
        }
    }
}
