package com.pugazhtex.controller;

import com.pugazhtex.dto.AuthDto.UserDto;
import com.pugazhtex.dto.DashboardDto.DashboardStatsResponse;
import com.pugazhtex.dto.EnquiryDto.EnquiryResponse;
import com.pugazhtex.dto.OrderDto.OrderResponse;
import com.pugazhtex.model.Notification;
import com.pugazhtex.model.Role;
import com.pugazhtex.repository.UserRepository;
import com.pugazhtex.service.DashboardService;
import com.pugazhtex.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {

    private final DashboardService dashboardService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public AdminDashboardController(
            DashboardService dashboardService,
            NotificationService notificationService,
            UserRepository userRepository) {
        this.dashboardService = dashboardService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    @GetMapping("/dashboard/statistics")
    public ResponseEntity<DashboardStatsResponse> getStatistics() {
        return ResponseEntity.ok(dashboardService.getStatistics());
    }

    @GetMapping("/dashboard/recent-orders")
    public ResponseEntity<List<OrderResponse>> getRecentOrders() {
        return ResponseEntity.ok(dashboardService.getRecentOrders());
    }

    @GetMapping("/dashboard/recent-enquiries")
    public ResponseEntity<List<EnquiryResponse>> getRecentEnquiries() {
        return ResponseEntity.ok(dashboardService.getRecentEnquiries());
    }

    @GetMapping("/dashboard/recent-members")
    public ResponseEntity<List<UserDto>> getRecentMembers() {
        return ResponseEntity.ok(dashboardService.getRecentMembers());
    }

    @GetMapping("/customers")
    public ResponseEntity<List<UserDto>> getAllCustomers() {
        List<UserDto> customers = userRepository.findByRoleOrderByCreatedAtDesc(Role.MEMBER)
                .stream()
                .map(UserDto::new)
                .collect(Collectors.toList());
        return ResponseEntity.ok(customers);
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<Notification>> getAllNotifications() {
        return ResponseEntity.ok(notificationService.getAllNotifications());
    }
}
