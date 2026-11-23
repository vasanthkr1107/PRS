package com.pugazhtex.controller;

import com.pugazhtex.dto.ProductDto.ProductResponse;
import com.pugazhtex.service.WishlistService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getWishlist(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(wishlistService.getWishlistProducts(userId));
    }

    @GetMapping("/check/{productId}")
    public ResponseEntity<Map<String, Boolean>> checkWishlist(
            HttpServletRequest request,
            @PathVariable String productId) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        boolean inWish = wishlistService.isInWishlist(userId, productId);
        return ResponseEntity.ok(Collections.singletonMap("inWishlist", inWish));
    }

    @PostMapping("/{productId}")
    public ResponseEntity<Map<String, String>> addToWishlist(
            HttpServletRequest request,
            @PathVariable String productId) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        wishlistService.addToWishlist(userId, productId);
        return ResponseEntity.ok(Collections.singletonMap("message", "Product added to wishlist"));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Map<String, String>> removeFromWishlist(
            HttpServletRequest request,
            @PathVariable String productId) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        wishlistService.removeFromWishlist(userId, productId);
        return ResponseEntity.ok(Collections.singletonMap("message", "Product removed from wishlist"));
    }
}
