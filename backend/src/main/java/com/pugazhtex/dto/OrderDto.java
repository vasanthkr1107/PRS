package com.pugazhtex.dto;

import com.pugazhtex.model.Order;
import com.pugazhtex.model.OrderItem;
import com.pugazhtex.model.OrderStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class OrderDto {

    public static class CreateOrderRequest {
        @NotBlank(message = "Delivery type is required")
        @Pattern(regexp = "^(DOORSTEP_DELIVERY|SHOWROOM_PICKUP)$", message = "Delivery type must be DOORSTEP_DELIVERY or SHOWROOM_PICKUP")
        private String deliveryType; // DOORSTEP_DELIVERY or SHOWROOM_PICKUP

        @NotBlank(message = "Customer name is required")
        private String customerName;

        @NotBlank(message = "Customer phone is required")
        private String customerPhone;

        @Email(message = "Invalid email format")
        private String customerEmail;

        @Size(max = 500, message = "Shipping address must not exceed 500 characters")
        private String shippingAddress;

        @Size(max = 1000, message = "Order notes must not exceed 1000 characters")
        private String orderNotes;

        public String getDeliveryType() { return deliveryType; }
        public void setDeliveryType(String deliveryType) { this.deliveryType = deliveryType; }

        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }

        public String getCustomerPhone() { return customerPhone; }
        public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

        public String getCustomerEmail() { return customerEmail; }
        public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

        public String getShippingAddress() { return shippingAddress; }
        public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

        public String getOrderNotes() { return orderNotes; }
        public void setOrderNotes(String orderNotes) { this.orderNotes = orderNotes; }
    }

    public static class OrderItemResponse {
        private Long id;
        private String productId;
        private String productName;
        private String productImage;
        private BigDecimal unitPrice;
        private Integer quantity;
        private BigDecimal lineTotal;

        public OrderItemResponse() {}

        public OrderItemResponse(OrderItem item) {
            this.id = item.getId();
            this.productId = item.getProductId();
            this.productName = item.getProductName();
            this.productImage = item.getProductImage();
            this.unitPrice = item.getUnitPrice();
            this.quantity = item.getQuantity();
            this.lineTotal = item.getLineTotal();
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }

        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }

        public String getProductImage() { return productImage; }
        public void setProductImage(String productImage) { this.productImage = productImage; }

        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }

        public BigDecimal getLineTotal() { return lineTotal; }
        public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    }

    public static class OrderResponse {
        private Long id;
        private String orderReference;
        private BigDecimal subtotal;
        private BigDecimal shippingFee;
        private BigDecimal totalAmount;
        private OrderStatus status;
        private String deliveryType;
        private String customerName;
        private String customerPhone;
        private String customerEmail;
        private String shippingAddress;
        private String orderNotes;
        private String adminNotes;
        private LocalDateTime createdAt;
        private List<OrderItemResponse> items = new ArrayList<>();

        public OrderResponse() {}

        public OrderResponse(Order o) {
            this(o, o.getItems());
        }

        public OrderResponse(Order o, List<OrderItem> preloadedItems) {
            this.id = o.getId();
            this.orderReference = o.getOrderReference();
            this.subtotal = o.getSubtotal();
            this.shippingFee = o.getShippingFee();
            this.totalAmount = o.getTotalAmount();
            this.status = o.getStatus();
            this.deliveryType = o.getDeliveryType();
            this.customerName = o.getCustomerName();
            this.customerPhone = o.getCustomerPhone();
            this.customerEmail = o.getCustomerEmail();
            this.shippingAddress = o.getShippingAddress();
            this.orderNotes = o.getOrderNotes();
            this.adminNotes = o.getAdminNotes();
            this.createdAt = o.getCreatedAt();
            if (preloadedItems != null) {
                this.items = preloadedItems.stream().map(OrderItemResponse::new).collect(Collectors.toList());
            }
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getOrderReference() { return orderReference; }
        public void setOrderReference(String orderReference) { this.orderReference = orderReference; }

        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

        public BigDecimal getShippingFee() { return shippingFee; }
        public void setShippingFee(BigDecimal shippingFee) { this.shippingFee = shippingFee; }

        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

        public OrderStatus getStatus() { return status; }
        public void setStatus(OrderStatus status) { this.status = status; }

        public String getDeliveryType() { return deliveryType; }
        public void setDeliveryType(String deliveryType) { this.deliveryType = deliveryType; }

        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }

        public String getCustomerPhone() { return customerPhone; }
        public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

        public String getCustomerEmail() { return customerEmail; }
        public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

        public String getShippingAddress() { return shippingAddress; }
        public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

        public String getOrderNotes() { return orderNotes; }
        public void setOrderNotes(String orderNotes) { this.orderNotes = orderNotes; }

        public String getAdminNotes() { return adminNotes; }
        public void setAdminNotes(String adminNotes) { this.adminNotes = adminNotes; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

        public List<OrderItemResponse> getItems() { return items; }
        public void setItems(List<OrderItemResponse> items) { this.items = items; }
    }

    public static class UpdateOrderStatusRequest {
        @NotNull(message = "Order status is required")
        private OrderStatus status;

        private String adminNotes;

        public OrderStatus getStatus() { return status; }
        public void setStatus(OrderStatus status) { this.status = status; }

        public String getAdminNotes() { return adminNotes; }
        public void setAdminNotes(String adminNotes) { this.adminNotes = adminNotes; }
    }
}
