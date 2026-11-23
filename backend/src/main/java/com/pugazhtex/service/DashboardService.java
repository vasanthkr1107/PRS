package com.pugazhtex.service;

import com.pugazhtex.dto.DashboardDto.DashboardStatsResponse;
import com.pugazhtex.dto.EnquiryDto.EnquiryResponse;
import com.pugazhtex.dto.OrderDto.OrderResponse;
import com.pugazhtex.dto.AuthDto.UserDto;
import com.pugazhtex.model.EnquiryStatus;
import com.pugazhtex.model.OrderStatus;
import com.pugazhtex.model.Role;
import com.pugazhtex.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final EnquiryRepository enquiryRepository;

    public DashboardService(
            UserRepository userRepository,
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            OrderRepository orderRepository,
            EnquiryRepository enquiryRepository) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderRepository = orderRepository;
        this.enquiryRepository = enquiryRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getStatistics() {
        DashboardStatsResponse stats = new DashboardStatsResponse();

        stats.setTotalMembers(userRepository.countByRole(Role.MEMBER));
        stats.setTotalProducts(productRepository.count());
        stats.setTotalCategories(categoryRepository.count());

        stats.setTotalOrders(orderRepository.count());
        stats.setPendingOrders(orderRepository.countByStatus(OrderStatus.PENDING));
        stats.setConfirmedOrders(orderRepository.countByStatus(OrderStatus.CONFIRMED));
        stats.setProcessingOrders(orderRepository.countByStatus(OrderStatus.PROCESSING));
        stats.setCompletedOrders(orderRepository.countByStatus(OrderStatus.DELIVERED));
        stats.setCancelledOrders(orderRepository.countByStatus(OrderStatus.CANCELLED));

        // Calculate total revenue from non-cancelled orders
        BigDecimal revenue = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(o -> o.getTotalAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.setTotalRevenue(revenue);

        stats.setTotalEnquiries(enquiryRepository.count());
        long unanswered = enquiryRepository.countByStatus(EnquiryStatus.NEW);
        stats.setUnansweredEnquiries(unanswered);

        return stats;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getRecentOrders() {
        return orderRepository.findTop5ByOrderByCreatedAtDesc()
                .stream()
                .map(OrderResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EnquiryResponse> getRecentEnquiries() {
        return enquiryRepository.findTop5ByOrderByCreatedAtDesc()
                .stream()
                .map(EnquiryResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UserDto> getRecentMembers() {
        return userRepository.findTop5ByRoleOrderByCreatedAtDesc(Role.MEMBER)
                .stream()
                .map(UserDto::new)
                .collect(Collectors.toList());
    }
}
