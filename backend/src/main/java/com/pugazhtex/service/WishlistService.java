package com.pugazhtex.service;

import com.pugazhtex.dto.ProductDto.ProductResponse;
import com.pugazhtex.model.Product;
import com.pugazhtex.model.User;
import com.pugazhtex.model.Wishlist;
import com.pugazhtex.repository.ProductRepository;
import com.pugazhtex.repository.UserRepository;
import com.pugazhtex.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public WishlistService(
            WishlistRepository wishlistRepository,
            ProductRepository productRepository,
            UserRepository userRepository) {
        this.wishlistRepository = wishlistRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getWishlistProducts(Long userId) {
        return wishlistRepository.findByUser_Id(userId)
                .stream()
                .map(w -> new ProductResponse(w.getProduct()))
                .collect(Collectors.toList());
    }

    public boolean isInWishlist(Long userId, String productId) {
        return wishlistRepository.existsByUser_IdAndProduct_Id(userId, productId);
    }

    @Transactional
    public void addToWishlist(Long userId, String productId) {
        if (!wishlistRepository.existsByUser_IdAndProduct_Id(userId, productId)) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));
            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

            Wishlist wishlist = new Wishlist(user, product);
            wishlistRepository.save(wishlist);
        }
    }

    @Transactional
    public void removeFromWishlist(Long userId, String productId) {
        wishlistRepository.deleteByUser_IdAndProduct_Id(userId, productId);
    }
}
