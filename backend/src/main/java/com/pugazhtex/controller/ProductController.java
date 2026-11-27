package com.pugazhtex.controller;

import com.pugazhtex.dto.PageResponse;
import com.pugazhtex.dto.ProductDto.*;
import com.pugazhtex.service.ProductImageService;
import com.pugazhtex.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
public class ProductController {

    private final ProductService productService;
    private final ProductImageService productImageService;

    public ProductController(ProductService productService, ProductImageService productImageService) {
        this.productService = productService;
        this.productImageService = productImageService;
    }

    // Public Product Endpoints
    @GetMapping("/api/products")
    public ResponseEntity<PageResponse<ProductResponse>> getAllProducts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false) Boolean trending,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ResponseEntity.ok(productService.getAllProducts(
                category, inStock, featured, trending, PageResponse.toPageable(page, size)));
    }

    @GetMapping("/api/products/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable String id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping("/api/products/{productId}/images")
    public ResponseEntity<List<ProductImageResponse>> getProductImages(@PathVariable String productId) {
        return ResponseEntity.ok(productImageService.getProductImages(productId));
    }

    // Admin Product Management
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/admin/products")
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductUpsertRequest req) {
        return ResponseEntity.ok(productService.createProduct(req));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/admin/products/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable String id,
            @Valid @RequestBody ProductUpsertRequest req) {
        return ResponseEntity.ok(productService.updateProduct(id, req));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/admin/products/{id}")
    public ResponseEntity<Map<String, String>> deleteProduct(@PathVariable String id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(Collections.singletonMap("message", "Product deleted successfully"));
    }

    // Admin Product Image Upload & Management (Up to 5 images per product, 5MB each)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(value = "/api/admin/products/{productId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<ProductImageResponse>> uploadProductImages(
            @PathVariable String productId,
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(value = "primaryIndex", required = false) Integer primaryIndex) throws IOException {
        return ResponseEntity.ok(productImageService.uploadProductImages(productId, files, primaryIndex));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/admin/products/{productId}/images/{imageId}/primary")
    public ResponseEntity<List<ProductImageResponse>> setPrimaryProductImage(
            @PathVariable String productId,
            @PathVariable Long imageId) {
        return ResponseEntity.ok(productImageService.setPrimaryImage(productId, imageId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/admin/products/{productId}/images/{imageId}")
    public ResponseEntity<List<ProductImageResponse>> deleteProductImage(
            @PathVariable String productId,
            @PathVariable Long imageId) {
        return ResponseEntity.ok(productImageService.deleteProductImage(productId, imageId));
    }
}
