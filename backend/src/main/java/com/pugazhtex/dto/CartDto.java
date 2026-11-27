package com.pugazhtex.dto;

import com.pugazhtex.model.Cart;
import com.pugazhtex.model.CartItem;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CartDto {

    public static class CartItemResponse {
        private Long id;
        private String productId;
        private String productName;
        private String productImage;
        private BigDecimal price;
        private Integer quantity;
        private BigDecimal lineTotal;

        public CartItemResponse() {}

        public CartItemResponse(CartItem item) {
            this.id = item.getId();
            if (item.getProduct() != null) {
                this.productId = item.getProduct().getId();
                this.productName = item.getProduct().getName();
                this.productImage = item.getProduct().getImage();
                this.price = item.getProduct().getPrice();
                this.quantity = item.getQuantity();
                this.lineTotal = this.price.multiply(BigDecimal.valueOf(this.quantity));
            }
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }

        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }

        public String getProductImage() { return productImage; }
        public void setProductImage(String productImage) { this.productImage = productImage; }

        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }

        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }

        public BigDecimal getLineTotal() { return lineTotal; }
        public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    }

    public static class CartResponse {
        private List<CartItemResponse> items = new ArrayList<>();
        private BigDecimal subtotal = BigDecimal.ZERO;
        private Integer totalQuantity = 0;

        public CartResponse() {}

        public CartResponse(Cart cart) {
            if (cart != null && cart.getItems() != null) {
                BigDecimal sum = BigDecimal.ZERO;
                int count = 0;
                for (CartItem item : cart.getItems()) {
                    CartItemResponse resp = new CartItemResponse(item);
                    this.items.add(resp);
                    sum = sum.add(resp.getLineTotal());
                    count += resp.getQuantity();
                }
                this.subtotal = sum;
                this.totalQuantity = count;
            }
        }

        public List<CartItemResponse> getItems() { return items; }
        public void setItems(List<CartItemResponse> items) { this.items = items; }

        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

        public Integer getTotalQuantity() { return totalQuantity; }
        public void setTotalQuantity(Integer totalQuantity) { this.totalQuantity = totalQuantity; }
    }

    public static class AddToCartRequest {
        @NotBlank(message = "Product ID is required")
        private String productId;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 10, message = "Quantity cannot exceed 10")
        private Integer quantity = 1;

        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }

        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
    }

    public static class UpdateCartItemRequest {
        @NotNull(message = "Quantity is required")
        @Min(value = 0, message = "Quantity cannot be negative")
        @Max(value = 10, message = "Quantity cannot exceed 10")
        private Integer quantity;

        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
    }
}
