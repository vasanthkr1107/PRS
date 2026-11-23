package com.pugazhtex.controller;

import com.pugazhtex.dto.OrderDto.*;
import com.pugazhtex.model.OrderStatus;
import com.pugazhtex.model.Role;
import com.pugazhtex.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Member Order Endpoints
    @PostMapping("/api/orders")
    public ResponseEntity<OrderResponse> createOrder(
            HttpServletRequest request,
            @Valid @RequestBody CreateOrderRequest req) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(orderService.createOrder(userId, req));
    }

    @GetMapping("/api/orders/my")
    public ResponseEntity<List<OrderResponse>> getMyOrders(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(orderService.getMyOrders(userId));
    }

    @GetMapping("/api/orders/{id}")
    public ResponseEntity<OrderResponse> getOrderById(
            HttpServletRequest request,
            @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        Role role = (Role) request.getAttribute("authenticatedRole");
        return ResponseEntity.ok(orderService.getOrderById(id, userId, role));
    }

    // Admin Order Endpoints
    @GetMapping("/api/admin/orders")
    public ResponseEntity<List<OrderResponse>> getAllOrders(
            @RequestParam(required = false) OrderStatus status) {
        return ResponseEntity.ok(orderService.getAllOrders(status));
    }

    @PutMapping("/api/admin/orders/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest req) {
        return ResponseEntity.ok(orderService.updateOrderStatus(id, req));
    }
}
