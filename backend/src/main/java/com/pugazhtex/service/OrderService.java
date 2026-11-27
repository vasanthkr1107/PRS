package com.pugazhtex.service;

import com.pugazhtex.dto.OrderDto.*;
import com.pugazhtex.dto.PageResponse;
import com.pugazhtex.exception.OutOfStockException;
import com.pugazhtex.exception.ResourceNotFoundException;
import com.pugazhtex.model.*;
import com.pugazhtex.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.*;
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

        // Sort cart items by productId to acquire row locks in deterministic order and avoid deadlocks
        List<CartItem> sortedItems = new ArrayList<>(cart.getItems());
        sortedItems.sort(Comparator.comparing(ci -> ci.getProduct().getId()));

        // Atomically decrement stock and calculate exact subtotal using live MySQL prices
        BigDecimal subtotal = BigDecimal.ZERO;

        for (CartItem cartItem : sortedItems) {
            Product product = productRepository.findById(cartItem.getProduct().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found: " + cartItem.getProduct().getId()));

            int updated = productRepository.decrementStock(product.getId(), cartItem.getQuantity());
            if (updated == 0) {
                throw new OutOfStockException(product.getName() + " is out of stock");
            }

            BigDecimal unitPrice = product.getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            subtotal = subtotal.add(lineTotal);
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
        List<Order> orders = orderRepository.findByUser_IdOrderByCreatedAtDesc(userId);
        return mapOrdersWithBatchItems(orders);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, Long currentUserId, Role currentUserRole) {
        Order order = orderRepository.findDetailById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "ID", orderId));

        // Enforce data privacy: member can only view their own order
        if (currentUserRole == Role.MEMBER && !order.getUser().getId().equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized to view this order");
        }

        return new OrderResponse(order);
    }

    // Admin Operations
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getAllOrders(OrderStatus status, Pageable pageable) {
        Page<Order> page = (status != null)
                ? orderRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : orderRepository.findAllByOrderByCreatedAtDesc(pageable);

        List<OrderResponse> content = mapOrdersWithBatchItems(page.getContent());
        return PageResponse.of(page, content);
    }

    private List<OrderResponse> mapOrdersWithBatchItems(List<Order> orders) {
        if (orders == null || orders.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());
        Map<Long, List<OrderItem>> itemsByOrderId = orderItemRepository.findByOrder_IdIn(orderIds)
                .stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));

        return orders.stream()
                .map(o -> new OrderResponse(o, itemsByOrderId.getOrDefault(o.getId(), Collections.emptyList())))
                .collect(Collectors.toList());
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

        // Automatic atomic stock restoring when Order transitions to CANCELLED (sorted by productId)
        if (targetStatus == OrderStatus.CANCELLED) {
            List<OrderItem> restockItems = order.getItems().stream()
                    .filter(item -> item.getProductId() != null)
                    .sorted(Comparator.comparing(OrderItem::getProductId))
                    .collect(Collectors.toList());
            for (OrderItem item : restockItems) {
                productRepository.incrementStock(item.getProductId(), item.getQuantity());
            }
        }

        Order saved = orderRepository.save(order);
        return new OrderResponse(saved);
    }
}
