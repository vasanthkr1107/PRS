package com.pugazhtex.service;

import com.pugazhtex.dto.CartDto.*;
import com.pugazhtex.model.Cart;
import com.pugazhtex.model.CartItem;
import com.pugazhtex.model.Product;
import com.pugazhtex.model.User;
import com.pugazhtex.repository.CartItemRepository;
import com.pugazhtex.repository.CartRepository;
import com.pugazhtex.repository.ProductRepository;
import com.pugazhtex.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    public Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUser_Id(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));
            Cart newCart = new Cart(user);
            return cartRepository.save(newCart);
        });
    }

    @Transactional
    public CartResponse getCartResponse(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return new CartResponse(cart);
    }

    @Transactional
    public CartResponse addToCart(Long userId, AddToCartRequest req) {
        Cart cart = getOrCreateCart(userId);
        Product product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + req.getProductId()));

        if (!Boolean.TRUE.equals(product.getInStock()) || (product.getStockQuantity() != null && product.getStockQuantity() <= 0)) {
            throw new IllegalArgumentException("Product '" + product.getName() + "' is currently out of stock");
        }

        Optional<CartItem> existingItem = cartItemRepository.findByCart_IdAndProduct_Id(cart.getId(), product.getId());
        int desiredQty = existingItem.map(item -> item.getQuantity() + req.getQuantity()).orElse(req.getQuantity());

        if (product.getStockQuantity() != null && desiredQty > product.getStockQuantity()) {
            throw new IllegalArgumentException("Requested quantity (" + desiredQty + ") exceeds available stock (" + product.getStockQuantity() + ") for '" + product.getName() + "'");
        }

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            item.setQuantity(desiredQty);
            cartItemRepository.save(item);
        } else {
            CartItem newItem = new CartItem(cart, product, req.getQuantity());
            cartItemRepository.save(newItem);
            cart.getItems().add(newItem);
        }
        cartRepository.save(cart);

        return new CartResponse(cart);
    }

    @Transactional
    public CartResponse updateCartItem(Long userId, Long itemId, Integer quantity) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new AccessDeniedException("Unauthorized to modify this cart item");
        }

        if (quantity <= 0) {
            cart.getItems().removeIf(i -> i.getId().equals(itemId));
            cartItemRepository.delete(item);
        } else {
            Product product = item.getProduct();
            if (product != null && product.getStockQuantity() != null && quantity > product.getStockQuantity()) {
                throw new IllegalArgumentException("Requested quantity (" + quantity + ") exceeds available stock (" + product.getStockQuantity() + ")");
            }
            item.setQuantity(quantity);
            cartItemRepository.save(item);
        }
        cartRepository.save(cart);

        return new CartResponse(cart);
    }

    @Transactional
    public CartResponse removeCartItem(Long userId, String target) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = null;

        try {
            Long itemId = Long.parseLong(target);
            item = cartItemRepository.findById(itemId).orElse(null);
        } catch (NumberFormatException ignored) {}

        if (item == null) {
            item = cart.getItems().stream()
                    .filter(i -> i.getProduct().getId().equalsIgnoreCase(target))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Cart item not found: " + target));
        }

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new AccessDeniedException("Unauthorized to delete this cart item");
        }

        Long toRemoveId = item.getId();
        cart.getItems().removeIf(i -> i.getId().equals(toRemoveId));
        cartItemRepository.delete(item);
        cartRepository.save(cart);

        return new CartResponse(cart);
    }

    @Transactional
    public void clearCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        cart.getItems().clear();
        cartItemRepository.deleteByCart_Id(cart.getId());
        cartRepository.save(cart);
    }
}
