package com.pugazhtex.service;

import com.pugazhtex.dto.DashboardDto.DashboardStatsResponse;
import com.pugazhtex.dto.EnquiryDto.EnquiryResponse;
import com.pugazhtex.dto.OrderDto.OrderResponse;
import com.pugazhtex.dto.AuthDto.UserDto;
import com.pugazhtex.model.*;
import com.pugazhtex.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final EnquiryRepository enquiryRepository;
    private final EnquiryMessageRepository enquiryMessageRepository;

    public DashboardService(
            UserRepository userRepository,
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            EnquiryRepository enquiryRepository,
            EnquiryMessageRepository enquiryMessageRepository) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.enquiryRepository = enquiryRepository;
        this.enquiryMessageRepository = enquiryMessageRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getStatistics() {
        DashboardStatsResponse stats = new DashboardStatsResponse();

        stats.setTotalMembers(userRepository.countByRole(Role.MEMBER));
        stats.setTotalProducts(productRepository.count());
        stats.setTotalCategories(categoryRepository.count());

        // Single SQL GROUP BY query for all order status counts + total orders
        Map<OrderStatus, Long> statusCounts = new EnumMap<>(OrderStatus.class);
        long totalOrders = 0L;
        for (Object[] row : orderRepository.countOrdersGroupedByStatus()) {
            OrderStatus st = (OrderStatus) row[0];
            long count = ((Number) row[1]).longValue();
            if (st != null) {
                statusCounts.put(st, count);
            }
            totalOrders += count;
        }
        stats.setTotalOrders(totalOrders);
        stats.setPendingOrders(statusCounts.getOrDefault(OrderStatus.PENDING, 0L));
        stats.setConfirmedOrders(statusCounts.getOrDefault(OrderStatus.CONFIRMED, 0L));
        stats.setProcessingOrders(statusCounts.getOrDefault(OrderStatus.PROCESSING, 0L));
        stats.setCompletedOrders(statusCounts.getOrDefault(OrderStatus.DELIVERED, 0L));
        stats.setCancelledOrders(statusCounts.getOrDefault(OrderStatus.CANCELLED, 0L));

        // Single SQL SUM aggregate query for revenue from non-cancelled orders
        BigDecimal revenue = orderRepository.sumNonCancelledRevenue();
        stats.setTotalRevenue(revenue != null ? revenue : BigDecimal.ZERO);

        stats.setTotalEnquiries(enquiryRepository.count());
        stats.setUnansweredEnquiries(enquiryRepository.countByStatus(EnquiryStatus.NEW));

        return stats;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getRecentOrders() {
        List<Order> orders = orderRepository.findTop5ByOrderByCreatedAtDesc();
        if (orders.isEmpty()) {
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

    @Transactional(readOnly = true)
    public List<EnquiryResponse> getRecentEnquiries() {
        List<Enquiry> enquiries = enquiryRepository.findTop5ByOrderByCreatedAtDesc();
        if (enquiries.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> enquiryIds = enquiries.stream().map(Enquiry::getId).collect(Collectors.toList());
        Map<Long, List<EnquiryMessage>> messagesByEnquiryId = enquiryMessageRepository
                .findByEnquiry_IdInOrderByCreatedAtAsc(enquiryIds)
                .stream()
                .collect(Collectors.groupingBy(EnquiryMessage::getEnquiryId));

        return enquiries.stream()
                .map(e -> new EnquiryResponse(e, messagesByEnquiryId.getOrDefault(e.getId(), Collections.emptyList())))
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
