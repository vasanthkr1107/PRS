package com.pugazhtex.service;

import com.pugazhtex.dto.OrderDto.*;
import com.pugazhtex.exception.ResourceNotFoundException;
import com.pugazhtex.model.*;
import com.pugazhtex.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;
    private final SecureRandom random = new SecureRandom();

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            UserRepository userRepository,
            ProductRepository productRepository,
            NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public OrderResponse createOrder(Long userId, CreateOrderRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Cart cart = cartRepository.findByUser_Id(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found"));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new IllegalArgumentException("Your shopping cart is empty");
        }

        // Validate stock and calculate exact subtotal using live MySQL prices
        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> orderItemsToSave = new ArrayList<>();

        for (CartItem cartItem : cart.getItems()) {
            Product product = productRepository.findById(cartItem.getProduct().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found: " + cartItem.getProduct().getId()));

            if (!Boolean.TRUE.equals(product.getInStock())) {
                throw new IllegalArgumentException("Product '" + product.getName() + "' is currently out of stock");
            }

            if (product.getStockQuantity() != null && product.getStockQuantity() < cartItem.getQuantity()) {
                throw new IllegalArgumentException("Insufficient stock for '" + product.getName() + "'. Available: " + product.getStockQuantity());
            }

            BigDecimal unitPrice = product.getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            subtotal = subtotal.add(lineTotal);

            // Deduct stock quantity safely
            if (product.getStockQuantity() != null) {
                product.setStockQuantity(product.getStockQuantity() - cartItem.getQuantity());
                if (product.getStockQuantity() == 0) {
                    product.setInStock(false);
                }
                productRepository.save(product);
            }
        }

        BigDecimal shippingFee = BigDecimal.ZERO; // Free delivery / boutique courtesy
        BigDecimal totalAmount = subtotal.add(shippingFee);

        // Generate unique reference PT-2026-XXXXXX
        String orderRef;
        do {
            orderRef = "PT-2026-" + String.format("%06d", random.nextInt(1000000));
        } while (orderRepository.findByOrderReference(orderRef).isPresent());

        Order order = new Order();
        order.setOrderReference(orderRef);
        order.setUser(user);
        order.setSubtotal(subtotal);
        order.setShippingFee(shippingFee);
        order.setTotalAmount(totalAmount);
        order.setStatus(OrderStatus.PENDING);
        order.setDeliveryType(req.getDeliveryType());
        order.setCustomerName(req.getCustomerName().trim());
        order.setCustomerPhone(req.getCustomerPhone().trim());
        order.setCustomerEmail(req.getCustomerEmail() != null ? req.getCustomerEmail().trim() : user.getEmail());
        order.setShippingAddress(req.getShippingAddress());
        order.setOrderNotes(req.getOrderNotes());

        Order savedOrder = orderRepository.save(order);

        // Save order items
        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            BigDecimal unitPrice = product.getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));

            OrderItem orderItem = new OrderItem(
                    savedOrder,
                    product,
                    product.getName(),
                    product.getImage(),
                    unitPrice,
                    cartItem.getQuantity(),
                    lineTotal
            );
            orderItemRepository.save(orderItem);
            savedOrder.getItems().add(orderItem);
        }

        // Clear member cart after successful order creation
        cartItemRepository.deleteByCart_Id(cart.getId());

        // Dispatch Mobile Order Notification to Admin (9003728704)
        notificationService.sendAdminOrderNotification(savedOrder);

        return new OrderResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(Long userId) {
        return orderRepository.findByUser_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(OrderResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, Long currentUserId, Role currentUserRole) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "ID", orderId));

        // Enforce data privacy: member can only view their own order
        if (currentUserRole == Role.MEMBER && !order.getUser().getId().equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized to view this order");
        }

        return new OrderResponse(order);
    }

    // Admin Operations
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders(OrderStatus status) {
        List<Order> list = (status != null)
                ? orderRepository.findByStatusOrderByCreatedAtDesc(status)
                : orderRepository.findAllByOrderByCreatedAtDesc();

        return list.stream().map(OrderResponse::new).collect(Collectors.toList());
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, UpdateOrderStatusRequest req) {
        // Pessimistic lock ensures concurrent requests cannot bypass status progression
        Order order = orderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "ID", orderId));

        OrderStatus currentStatus = order.getStatus();
        OrderStatus targetStatus = req.getStatus();

        if (targetStatus == null) {
            throw new IllegalArgumentException("Target order status is required");
        }

        // If status remains the same, allow updating internal admin notes only
        if (currentStatus == targetStatus) {
            if (req.getAdminNotes() != null) {
                order.setAdminNotes(req.getAdminNotes());
                order = orderRepository.save(order);
            }
            return new OrderResponse(order);
        }

        // Terminal status check: DELIVERED or CANCELLED orders cannot be modified
        if (currentStatus.isTerminal()) {
            throw new IllegalStateException("Order #" + order.getOrderReference() + 
                    " is permanently locked in '" + currentStatus + "' status and cannot be modified.");
        }

        // Strict immediate-step progression check
        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new IllegalStateException("Invalid order status transition from '" + currentStatus + 
                    "' to '" + targetStatus + "'. Allowed transitions: " + OrderStatus.getAllowedNextStatuses(currentStatus));
        }

        order.setStatus(targetStatus);
        if (req.getAdminNotes() != null) {
            order.setAdminNotes(req.getAdminNotes());
        }

        // Automatic Stock Restoring when Order transitions to CANCELLED
        if (targetStatus == OrderStatus.CANCELLED) {
            for (OrderItem item : order.getItems()) {
                if (item.getProduct() != null) {
                    Product prod = item.getProduct();
                    int restoredStock = prod.getStockQuantity() + item.getQuantity();
                    prod.setStockQuantity(restoredStock);
                    if (restoredStock > 0) {
                        prod.setInStock(true);
                    }
                    productRepository.save(prod);
                }
            }
        }

        Order saved = orderRepository.save(order);
        return new OrderResponse(saved);
    }
}
