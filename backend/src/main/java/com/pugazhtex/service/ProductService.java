package com.pugazhtex.service;

import com.pugazhtex.dto.PageResponse;
import com.pugazhtex.dto.ProductDto.*;
import com.pugazhtex.exception.ResourceNotFoundException;
import com.pugazhtex.model.Category;
import com.pugazhtex.model.Product;
import com.pugazhtex.model.ProductImage;
import com.pugazhtex.repository.CategoryRepository;
import com.pugazhtex.repository.ProductImageRepository;
import com.pugazhtex.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductImageRepository productImageRepository;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            ProductImageRepository productImageRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productImageRepository = productImageRepository;
    }

    public PageResponse<ProductResponse> getAllProducts(
            String categoryId,
            Boolean inStockOnly,
            Boolean featuredOnly,
            Boolean trendingOnly,
            Pageable pageable) {
        Page<Product> page;
        if (categoryId != null && !categoryId.trim().isEmpty() && !"all".equalsIgnoreCase(categoryId)) {
            page = productRepository.findByCategory_Id(categoryId.trim(), pageable);
        } else if (Boolean.TRUE.equals(featuredOnly)) {
            page = productRepository.findByIsFeaturedTrue(pageable);
        } else if (Boolean.TRUE.equals(trendingOnly)) {
            page = productRepository.findByIsTrendingTrue(pageable);
        } else if (Boolean.TRUE.equals(inStockOnly)) {
            page = productRepository.findByInStockTrue(pageable);
        } else {
            page = productRepository.findAll(pageable);
        }

        List<Product> products = page.getContent();
        if (products.isEmpty()) {
            return PageResponse.of(page, Collections.emptyList());
        }

        List<String> ids = products.stream().map(Product::getId).collect(Collectors.toList());
        Map<String, List<ProductImage>> imagesByProductId = productImageRepository
                .findByProduct_IdInOrderByIsPrimaryDescDisplayOrderAsc(ids)
                .stream()
                .collect(Collectors.groupingBy(ProductImage::getProductId));

        List<ProductResponse> responses = products.stream()
                .map(p -> new ProductResponse(p, imagesByProductId.getOrDefault(p.getId(), Collections.emptyList())))
                .collect(Collectors.toList());

        return PageResponse.of(page, responses);
    }

    public ProductResponse getProductById(String id) {
        Product p = productRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "ID", id));
        return new ProductResponse(p);
    }

    @Transactional
    public ProductResponse createProduct(ProductUpsertRequest req) {
        Category category = categoryRepository.findById(req.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "ID", req.getCategoryId()));

        String productId = (req.getId() != null && !req.getId().trim().isEmpty())
                ? req.getId().trim()
                : "saree-" + UUID.randomUUID().toString().substring(0, 8);

        if (productRepository.existsById(productId)) {
            throw new IllegalArgumentException("A product with ID '" + productId + "' already exists");
        }

        Product product = new Product();
        product.setId(productId);
        populateProductFromRequest(product, req, category);

        Product saved = productRepository.save(product);

        // Save Gallery Images
        saveGalleryImages(saved, req.getGallery(), req.getImage());

        return new ProductResponse(productRepository.findDetailById(saved.getId()).orElse(saved));
    }

    @Transactional
    public ProductResponse updateProduct(String id, ProductUpsertRequest req) {
        Product product = productRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "ID", id));

        Category category = categoryRepository.findById(req.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "ID", req.getCategoryId()));

        populateProductFromRequest(product, req, category);
        Product saved = productRepository.save(product);

        // Preserve existing uploaded product images unless explicitly removed via image API
        return new ProductResponse(productRepository.findDetailById(saved.getId()).orElse(saved));
    }

    @Transactional
    public void deleteProduct(String id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "ID", id));
        productRepository.delete(product);
    }

    private void populateProductFromRequest(Product p, ProductUpsertRequest req, Category category) {
        p.setName(req.getName().trim());
        p.setCategory(category);
        p.setPrice(req.getPrice());
        p.setDiscountPrice(req.getDiscountPrice());
        p.setTag(req.getTag());
        if (req.getImage() != null && !req.getImage().trim().isEmpty()) {
            p.setImage(req.getImage().trim());
        } else if (p.getImage() == null || p.getImage().trim().isEmpty()) {
            p.setImage("/images/pugazh-royal-blue-copper-zari.jpg");
        }
        p.setDescription(req.getDescription());
        p.setFabric(req.getFabric());
        p.setZari(req.getZari());
        p.setColor(req.getColor());
        p.setBlousePiece(req.getBlousePiece());
        p.setLength(req.getLength());
        p.setCare(req.getCare());
        p.setOrigin(req.getOrigin());
        p.setStockQuantity(req.getStockQuantity() != null ? req.getStockQuantity() : 10);
        p.setInStock(req.getInStock() != null ? req.getInStock() : (p.getStockQuantity() > 0));
        p.setIsFeatured(req.getIsFeatured() != null ? req.getIsFeatured() : false);
        p.setIsTrending(req.getIsTrending() != null ? req.getIsTrending() : false);
    }

    private void saveGalleryImages(Product product, List<String> gallery, String primaryImage) {
        List<String> images = new ArrayList<>();
        if (gallery != null && !gallery.isEmpty()) {
            images.addAll(gallery);
        } else if (primaryImage != null && !primaryImage.trim().isEmpty()) {
            images.add(primaryImage.trim());
        } else if (product.getImage() != null && !product.getImage().trim().isEmpty()) {
            images.add(product.getImage().trim());
        }

        int order = 1;
        for (String url : images) {
            if (url != null && !url.trim().isEmpty()) {
                ProductImage img = new ProductImage(product, url.trim(), order);
                img.setIsPrimary(order == 1);
                productImageRepository.save(img);
                order++;
            }
        }
    }
}
