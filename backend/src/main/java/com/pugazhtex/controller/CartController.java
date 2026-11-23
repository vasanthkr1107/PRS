package com.pugazhtex.controller;

import com.pugazhtex.dto.CartDto.*;
import com.pugazhtex.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartResponse> getCart(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(cartService.getCartResponse(userId));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addToCart(
            HttpServletRequest request,
            @Valid @RequestBody AddToCartRequest req) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(cartService.addToCart(userId, req));
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<CartResponse> updateCartItem(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCartItemRequest req) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(cartService.updateCartItem(userId, id, req.getQuantity()));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<CartResponse> removeCartItem(
            HttpServletRequest request,
            @PathVariable String id) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(cartService.removeCartItem(userId, id));
    }

    @DeleteMapping
    public ResponseEntity<Map<String, String>> clearCart(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        cartService.clearCart(userId);
        return ResponseEntity.ok(Collections.singletonMap("message", "Cart cleared successfully"));
    }
}
