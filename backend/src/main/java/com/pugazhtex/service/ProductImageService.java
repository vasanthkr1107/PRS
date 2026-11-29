package com.pugazhtex.service;

import com.pugazhtex.dto.ProductDto.ProductImageResponse;
import com.pugazhtex.exception.ResourceNotFoundException;
import com.pugazhtex.model.Product;
import com.pugazhtex.model.ProductImage;
import com.pugazhtex.repository.OrderItemRepository;
import com.pugazhtex.repository.ProductImageRepository;
import com.pugazhtex.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages secure multipart product image uploads, magic-byte validation,
 * primary image selection, and safe file cleanup without breaking historical references.
 */
@Service
public class ProductImageService {

    private static final Logger log = LoggerFactory.getLogger(ProductImageService.class);
    private static final String DEFAULT_FALLBACK_IMAGE = "/images/pugazh-royal-blue-copper-zari.jpg";
    private static final int MAX_IMAGE_DIMENSION_PX = 1600;
    private static final float JPEG_COMPRESSION_QUALITY = 0.85f;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
    );

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final OrderItemRepository orderItemRepository;
    private final Path uploadRootDir;
    private final int maxImagesPerProduct;
    private final long maxFileSizeBytes;

    public ProductImageService(
            ProductRepository productRepository,
            ProductImageRepository productImageRepository,
            OrderItemRepository orderItemRepository,
            @Value("${app.upload.dir:uploads}") String uploadDirStr,
            @Value("${app.upload.max-images-per-product:5}") int maxImagesPerProduct,
            @Value("${app.upload.max-file-size-bytes:5242880}") long maxFileSizeBytes) {
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.orderItemRepository = orderItemRepository;
        this.uploadRootDir = Paths.get(uploadDirStr).toAbsolutePath().normalize();
        this.maxImagesPerProduct = maxImagesPerProduct;
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public static class PayloadTooLargeException extends RuntimeException {
        public PayloadTooLargeException(String message) {
            super(message);
        }
    }

    @Transactional(readOnly = true)
    public List<ProductImageResponse> getProductImages(String productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", "ID", productId);
        }
        return productImageRepository.findByProduct_IdOrderByIsPrimaryDescDisplayOrderAsc(productId)
                .stream()
                .map(ProductImageResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional
    public List<ProductImageResponse> uploadProductImages(
            String productId,
            List<MultipartFile> files,
            Integer primaryIndex) throws IOException {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "ID", productId));

        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("Please select at least one image file to upload.");
        }

        List<ProductImage> existing = productImageRepository.findByProduct_IdOrderByIsPrimaryDescDisplayOrderAsc(productId);
        // If product only has the auto-assigned placeholder image before first real upload, replace it cleanly
        boolean replacingInitialPlaceholder = existing.size() == 1
                && existing.get(0).getFileName() == null
                && DEFAULT_FALLBACK_IMAGE.equals(existing.get(0).getImageUrl())
                && DEFAULT_FALLBACK_IMAGE.equals(product.getImage());

        int effectiveExistingCount = replacingInitialPlaceholder ? 0 : existing.size();
        if (effectiveExistingCount + files.size() > maxImagesPerProduct) {
            throw new IllegalArgumentException("Maximum " + maxImagesPerProduct
                    + " photos allowed per saree product (currently " + effectiveExistingCount
                    + ", attempted to add " + files.size() + ").");
        }

        // Validate and re-encode ALL files up front (strips EXIF/GPS & polyglot payloads, caps at 1600px JPEG)
        List<ReencodedImage> validated = new ArrayList<>();
        for (MultipartFile file : files) {
            validated.add(validateAndReencodeImage(file));
        }

        if (replacingInitialPlaceholder) {
            ProductImage placeholder = existing.get(0);
            product.getGallery().removeIf(img -> img.getId().equals(placeholder.getId()));
            productImageRepository.delete(placeholder);
            productImageRepository.flush();
            existing = new ArrayList<>();
        }

        Path productUploadDir = uploadRootDir.resolve("products").normalize();
        if (!productUploadDir.startsWith(uploadRootDir)) {
            throw new IllegalStateException("Invalid storage configuration.");
        }
        Files.createDirectories(productUploadDir);

        boolean hasPrimaryAlready = existing.stream().anyMatch(img -> Boolean.TRUE.equals(img.getIsPrimary()));
        boolean overridePrimary = primaryIndex != null && primaryIndex >= 0 && primaryIndex < validated.size();

        if (overridePrimary && hasPrimaryAlready) {
            for (ProductImage img : existing) {
                if (Boolean.TRUE.equals(img.getIsPrimary())) {
                    img.setIsPrimary(false);
                    productImageRepository.save(img);
                }
            }
            hasPrimaryAlready = false;
        }

        int nextOrder = existing.stream()
                .map(ProductImage::getDisplayOrder)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0) + 1;

        List<Path> writtenPaths = new ArrayList<>();
        try {
            for (int i = 0; i < validated.size(); i++) {
                ReencodedImage imgData = validated.get(i);
                String safeFileName = UUID.randomUUID() + "." + imgData.extension();
                Path targetPath = productUploadDir.resolve(safeFileName).normalize();
                if (!targetPath.startsWith(productUploadDir)) {
                    throw new IllegalArgumentException("Invalid file destination.");
                }

                Files.write(targetPath, imgData.bytes());
                writtenPaths.add(targetPath);

                String relativeUrl = "/uploads/products/" + safeFileName;
                boolean makePrimary = overridePrimary
                        ? (i == primaryIndex)
                        : (!hasPrimaryAlready && i == 0);

                ProductImage entity = new ProductImage();
                entity.setProduct(product);
                entity.setImageUrl(relativeUrl);
                entity.setFileName(safeFileName);
                entity.setContentType(imgData.contentType());
                entity.setFileSize((long) imgData.bytes().length);
                entity.setDisplayOrder(nextOrder++);
                entity.setIsPrimary(makePrimary);
                ProductImage savedEntity = productImageRepository.save(entity);
                product.getGallery().add(savedEntity);

                if (makePrimary) {
                    product.setImage(relativeUrl);
                    hasPrimaryAlready = true;
                }
            }
            productRepository.save(product);
        } catch (RuntimeException | IOException ex) {
            // Rollback any physical files written during a failed batch
            for (Path p : writtenPaths) {
                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
            }
            throw ex;
        }

        return productImageRepository.findByProduct_IdOrderByIsPrimaryDescDisplayOrderAsc(productId)
                .stream()
                .map(ProductImageResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional
    public List<ProductImageResponse> setPrimaryImage(String productId, Long imageId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "ID", productId));

        ProductImage target = productImageRepository.findByIdAndProduct_Id(imageId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product Image", "ID", imageId));

        List<ProductImage> all = productImageRepository.findByProduct_IdOrderByIsPrimaryDescDisplayOrderAsc(productId);
        for (ProductImage img : all) {
            img.setIsPrimary(img.getId().equals(target.getId()));
            productImageRepository.save(img);
        }

        product.setImage(target.getImageUrl());
        productRepository.save(product);

        return productImageRepository.findByProduct_IdOrderByIsPrimaryDescDisplayOrderAsc(productId)
                .stream()
                .map(ProductImageResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional
    public List<ProductImageResponse> deleteProductImage(String productId, Long imageId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "ID", productId));

        ProductImage target = productImageRepository.findByIdAndProduct_Id(imageId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product Image", "ID", imageId));

        String deletedUrl = target.getImageUrl();
        boolean wasPrimary = Boolean.TRUE.equals(target.getIsPrimary());

        product.getGallery().removeIf(img -> img.getId().equals(imageId));
        productImageRepository.delete(target);
        productImageRepository.flush();

        List<ProductImage> remaining = productImageRepository.findByProduct_IdOrderByIsPrimaryDescDisplayOrderAsc(productId);
        if (wasPrimary) {
            if (!remaining.isEmpty()) {
                ProductImage nextPrimary = remaining.get(0);
                nextPrimary.setIsPrimary(true);
                productImageRepository.save(nextPrimary);
                product.setImage(nextPrimary.getImageUrl());
            } else {
                product.setImage(DEFAULT_FALLBACK_IMAGE);
            }
            productRepository.save(product);
        }

        // Safely delete physical file ONLY if it's an uploaded file not referenced by any other product or order item
        deleteFileIfUnreferenced(deletedUrl);

        return remaining.stream().map(ProductImageResponse::new).collect(Collectors.toList());
    }

    private void deleteFileIfUnreferenced(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/uploads/")) {
            return;
        }
        long otherProductRefs = productImageRepository.countByImageUrl(imageUrl);
        boolean usedInOrders = orderItemRepository.existsByProductImage(imageUrl);
        if (otherProductRefs == 0 && !usedInOrders) {
            String relativeSubPath = imageUrl.substring("/uploads/".length());
            Path filePath = uploadRootDir.resolve(relativeSubPath).normalize();
            if (filePath.startsWith(uploadRootDir)) {
                try {
                    Files.deleteIfExists(filePath);
                } catch (IOException ex) {
                    log.warn("Could not remove unreferenced uploaded file {}", relativeSubPath, ex);
                }
            }
        }
    }

    private record ReencodedImage(byte[] bytes, String extension, String contentType) {}

    private ReencodedImage validateAndReencodeImage(MultipartFile file) throws IOException {
        byte[] jpegBytes = validateAndReencodeToJpeg(file, MAX_IMAGE_DIMENSION_PX);
        return new ReencodedImage(jpegBytes, "jpg", "image/jpeg");
    }

    /**
     * Validates extension, MIME type, size limit, and magic bytes, then decodes and re-encodes the image
     * as a compressed JPEG capped at {@code maxDimensionPx} to strip EXIF/GPS metadata and polyglot payloads.
     */
    public byte[] validateAndReencodeToJpeg(MultipartFile file, int maxDimensionPx) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded image file must not be empty.");
        }

        if (file.getSize() > maxFileSizeBytes) {
            long maxMb = Math.max(1L, maxFileSizeBytes / (1024L * 1024L));
            throw new PayloadTooLargeException("Image '" + safeDisplayName(file.getOriginalFilename())
                    + "' exceeds maximum allowed size of " + maxMb + " MB.");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Invalid file name.");
        }

        String cleanName = Paths.get(originalFilename).getFileName().toString();
        if (cleanName.contains("..") || cleanName.contains("/") || cleanName.contains("\\") || cleanName.contains("\0")) {
            throw new IllegalArgumentException("Invalid characters in file name.");
        }

        int dotIndex = cleanName.lastIndexOf('.');
        if (dotIndex < 1 || dotIndex == cleanName.length() - 1) {
            throw new IllegalArgumentException("File must have a valid image extension (.jpg, .jpeg, .png, .webp).");
        }
        String extension = cleanName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported image format '." + extension + "'. Allowed formats: JPG, JPEG, PNG, WEBP.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Unsupported MIME type '" + contentType + "'. Allowed types: image/jpeg, image/png, image/webp.");
        }

        byte[] header = new byte[12];
        int bytesRead;
        try (InputStream is = file.getInputStream()) {
            bytesRead = is.read(header);
        }
        if (bytesRead < 4 || !matchesMagicBytes(header, bytesRead, extension)) {
            throw new IllegalArgumentException("File content does not match declared image format '" + extension.toUpperCase(Locale.ROOT) + "' (corrupted or spoofed file rejected).");
        }

        // Decode pixels via ImageIO and re-encode as compressed JPEG to strip EXIF/GPS and polyglot payloads
        BufferedImage decoded;
        try (InputStream is = file.getInputStream()) {
            decoded = ImageIO.read(is);
        }
        if (decoded == null || decoded.getWidth() <= 0 || decoded.getHeight() <= 0) {
            throw new IllegalArgumentException("Uploaded image could not be decoded (corrupted or unsupported image payload).");
        }

        return resizeAndEncodeJpeg(decoded, maxDimensionPx);
    }

    private byte[] resizeAndEncodeJpeg(BufferedImage source, int maxDimensionPx) throws IOException {
        int srcW = source.getWidth();
        int srcH = source.getHeight();
        int targetW = srcW;
        int targetH = srcH;

        if (srcW > maxDimensionPx || srcH > maxDimensionPx) {
            double scale = Math.min(
                    (double) maxDimensionPx / srcW,
                    (double) maxDimensionPx / srcH
            );
            targetW = Math.max(1, (int) Math.round(srcW * scale));
            targetH = Math.max(1, (int) Math.round(srcH * scale));
        }

        // Draw onto a fresh RGB canvas (flattens alpha on white & discards all EXIF/ICC/GPS/trailing bytes)
        BufferedImage cleanCanvas = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = cleanCanvas.createGraphics();
        try {
            g2d.setColor(Color.WHITE);
            g2d.fillRect(0, 0, targetW, targetH);
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.drawImage(source, 0, 0, targetW, targetH, null);
        } finally {
            g2d.dispose();
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new IllegalStateException("No JPEG ImageWriter available in JVM.");
        }
        ImageWriter writer = writers.next();
        try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(out)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(JPEG_COMPRESSION_QUALITY);
            }
            writer.write(null, new IIOImage(cleanCanvas, null, null), param);
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }

    private String safeDisplayName(String original) {
        if (original == null) return "file";
        return Paths.get(original).getFileName().toString();
    }

    private boolean matchesMagicBytes(byte[] header, int len, String ext) {
        if ("jpg".equals(ext) || "jpeg".equals(ext)) {
            return len >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
        }
        if ("png".equals(ext)) {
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
            return len >= 12
                    && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
        }
        return false;
    }
}
