package com.pugazhtex.dto;

import com.pugazhtex.model.Product;
import com.pugazhtex.model.ProductImage;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ProductDto {

    public static class ProductImageResponse {
        private Long id;
        private String productId;
        private String fileName;
        private String imageUrl;
        private String contentType;
        private Long fileSize;
        private Integer displayOrder;
        private Boolean isPrimary;
        private LocalDateTime createdAt;

        public ProductImageResponse() {}

        public ProductImageResponse(ProductImage img) {
            this.id = img.getId();
            this.productId = img.getProductId();
            this.fileName = img.getFileName();
            this.imageUrl = img.getImageUrl();
            this.contentType = img.getContentType();
            this.fileSize = img.getFileSize();
            this.displayOrder = img.getDisplayOrder();
            this.isPrimary = Boolean.TRUE.equals(img.getIsPrimary());
            this.createdAt = img.getCreatedAt();
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
        public String getContentType() { return contentType; }
        public void setContentType(String contentType) { this.contentType = contentType; }
        public Long getFileSize() { return fileSize; }
        public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
        public Integer getDisplayOrder() { return displayOrder; }
        public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }
        public Boolean getIsPrimary() { return isPrimary; }
        public void setIsPrimary(Boolean isPrimary) { this.isPrimary = isPrimary; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class ProductResponse {
        private String id;
        private String name;
        private String categoryId;
        private String categoryLabel;
        private BigDecimal price;
        private BigDecimal discountPrice;
        private String tag;
        private String image;
        private String description;
        private String fabric;
        private String zari;
        private String color;
        private String blousePiece;
        private String length;
        private String care;
        private String origin;
        private Integer stockQuantity;
        private Boolean inStock;
        private Boolean isFeatured;
        private Boolean isTrending;
        private BigDecimal rating;
        private Integer reviewsCount;
        private List<String> gallery = new ArrayList<>();
        private List<ProductImageResponse> images = new ArrayList<>();

        public ProductResponse() {}

        public ProductResponse(Product p) {
            this(p, p.getGallery());
        }

        public ProductResponse(Product p, List<ProductImage> preloadedImages) {
            this.id = p.getId();
            this.name = p.getName();
            if (p.getCategory() != null) {
                this.categoryId = p.getCategory().getId();
                this.categoryLabel = p.getCategory().getLabel();
            }
            this.price = p.getPrice();
            this.discountPrice = p.getDiscountPrice();
            this.tag = p.getTag();
            this.image = p.getImage();
            this.description = p.getDescription();
            this.fabric = p.getFabric();
            this.zari = p.getZari();
            this.color = p.getColor();
            this.blousePiece = p.getBlousePiece();
            this.length = p.getLength();
            this.care = p.getCare();
            this.origin = p.getOrigin();
            this.stockQuantity = p.getStockQuantity();
            this.inStock = p.getInStock();
            this.isFeatured = p.getIsFeatured();
            this.isTrending = p.getIsTrending();
            this.rating = p.getRating();
            this.reviewsCount = p.getReviewsCount();
            if (preloadedImages != null && !preloadedImages.isEmpty()) {
                List<ProductImage> ordered = preloadedImages.stream()
                        .sorted(Comparator
                                .comparing((ProductImage img) -> Boolean.TRUE.equals(img.getIsPrimary()) ? 0 : 1)
                                .thenComparing(img -> img.getDisplayOrder() != null ? img.getDisplayOrder() : 999))
                        .collect(Collectors.toList());
                this.images = ordered.stream().map(ProductImageResponse::new).collect(Collectors.toList());
                this.gallery = ordered.stream().map(ProductImage::getImageUrl).collect(Collectors.toList());
                // Ensure primary image URL stays synchronized
                ProductImage primaryImg = ordered.stream()
                        .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                        .findFirst()
                        .orElse(ordered.get(0));
                if (primaryImg != null && primaryImg.getImageUrl() != null) {
                    this.image = primaryImg.getImageUrl();
                }
            } else if (p.getImage() != null) {
                this.gallery.add(p.getImage());
            }
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getCategoryId() { return categoryId; }
        public void setCategoryId(String categoryId) { this.categoryId = categoryId; }

        public String getCategoryLabel() { return categoryLabel; }
        public void setCategoryLabel(String categoryLabel) { this.categoryLabel = categoryLabel; }

        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }

        public BigDecimal getDiscountPrice() { return discountPrice; }
        public void setDiscountPrice(BigDecimal discountPrice) { this.discountPrice = discountPrice; }

        public String getTag() { return tag; }
        public void setTag(String tag) { this.tag = tag; }

        public String getImage() { return image; }
        public void setImage(String image) { this.image = image; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getFabric() { return fabric; }
        public void setFabric(String fabric) { this.fabric = fabric; }

        public String getZari() { return zari; }
        public void setZari(String zari) { this.zari = zari; }

        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }

        public String getBlousePiece() { return blousePiece; }
        public void setBlousePiece(String blousePiece) { this.blousePiece = blousePiece; }

        public String getLength() { return length; }
        public void setLength(String length) { this.length = length; }

        public String getCare() { return care; }
        public void setCare(String care) { this.care = care; }

        public String getOrigin() { return origin; }
        public void setOrigin(String origin) { this.origin = origin; }

        public Integer getStockQuantity() { return stockQuantity; }
        public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }

        public Boolean getInStock() { return inStock; }
        public void setInStock(Boolean inStock) { this.inStock = inStock; }

        public Boolean getIsFeatured() { return isFeatured; }
        public void setIsFeatured(Boolean isFeatured) { this.isFeatured = isFeatured; }

        public Boolean getIsTrending() { return isTrending; }
        public void setIsTrending(Boolean isTrending) { this.isTrending = isTrending; }

        public BigDecimal getRating() { return rating; }
        public void setRating(BigDecimal rating) { this.rating = rating; }

        public Integer getReviewsCount() { return reviewsCount; }
        public void setReviewsCount(Integer reviewsCount) { this.reviewsCount = reviewsCount; }

        public List<String> getGallery() { return gallery; }
        public void setGallery(List<String> gallery) { this.gallery = gallery; }

        public List<ProductImageResponse> getImages() { return images; }
        public void setImages(List<ProductImageResponse> images) { this.images = images; }
    }

    public static class ProductUpsertRequest {
        private String id;

        @NotBlank(message = "Product name is required")
        private String name;

        @NotBlank(message = "Category is required")
        private String categoryId;

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than zero")
        private BigDecimal price;

        @DecimalMin(value = "0.0", message = "Discount price cannot be negative")
        private BigDecimal discountPrice;
        private String tag;

        // Optional when uploading local product images immediately via multipart endpoint
        private String image;

        private String description;
        private String fabric;
        private String zari;
        private String color;
        private String blousePiece;
        private String length;
        private String care;
        private String origin;

        @Min(value = 0, message = "Stock quantity cannot be negative")
        private Integer stockQuantity = 10;
        private Boolean inStock = true;
        private Boolean isFeatured = false;
        private Boolean isTrending = false;
        private List<String> gallery = new ArrayList<>();

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getCategoryId() { return categoryId; }
        public void setCategoryId(String categoryId) { this.categoryId = categoryId; }

        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }

        public BigDecimal getDiscountPrice() { return discountPrice; }
        public void setDiscountPrice(BigDecimal discountPrice) { this.discountPrice = discountPrice; }

        public String getTag() { return tag; }
        public void setTag(String tag) { this.tag = tag; }

        public String getImage() { return image; }
        public void setImage(String image) { this.image = image; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getFabric() { return fabric; }
        public void setFabric(String fabric) { this.fabric = fabric; }

        public String getZari() { return zari; }
        public void setZari(String zari) { this.zari = zari; }

        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }

        public String getBlousePiece() { return blousePiece; }
        public void setBlousePiece(String blousePiece) { this.blousePiece = blousePiece; }

        public String getLength() { return length; }
        public void setLength(String length) { this.length = length; }

        public String getCare() { return care; }
        public void setCare(String care) { this.care = care; }

        public String getOrigin() { return origin; }
        public void setOrigin(String origin) { this.origin = origin; }

        public Integer getStockQuantity() { return stockQuantity; }
        public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }

        public Boolean getInStock() { return inStock; }
        public void setInStock(Boolean inStock) { this.inStock = inStock; }

        public Boolean getIsFeatured() { return isFeatured; }
        public void setIsFeatured(Boolean isFeatured) { this.isFeatured = isFeatured; }

        public Boolean getIsTrending() { return isTrending; }
        public void setIsTrending(Boolean isTrending) { this.isTrending = isTrending; }

        public List<String> getGallery() { return gallery; }
        public void setGallery(List<String> gallery) { this.gallery = gallery; }
    }
}
