package com.pugazhtex.controller;

import com.pugazhtex.dto.AuthDto.UserDto;
import com.pugazhtex.dto.DashboardDto.DashboardStatsResponse;
import com.pugazhtex.dto.EnquiryDto.EnquiryResponse;
import com.pugazhtex.dto.NotificationDto;
import com.pugazhtex.dto.OrderDto.OrderResponse;
import com.pugazhtex.dto.PageResponse;
import com.pugazhtex.model.Notification;
import com.pugazhtex.model.Role;
import com.pugazhtex.model.User;
import com.pugazhtex.repository.UserRepository;
import com.pugazhtex.service.AuthService;
import com.pugazhtex.service.DashboardService;
import com.pugazhtex.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final DashboardService dashboardService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final AuthService authService;

    public AdminDashboardController(
            DashboardService dashboardService,
            NotificationService notificationService,
            UserRepository userRepository,
            AuthService authService) {
        this.dashboardService = dashboardService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.authService = authService;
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
    public ResponseEntity<PageResponse<UserDto>> getAllCustomers(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        Page<User> userPage = userRepository.findByRoleOrderByCreatedAtDesc(Role.MEMBER, PageResponse.toPageable(page, size));
        List<UserDto> customers = userPage.getContent()
                .stream()
                .map(UserDto::new)
                .collect(Collectors.toList());
        return ResponseEntity.ok(PageResponse.of(userPage, customers));
    }

    @PutMapping("/customers/{id}/status")
    public ResponseEntity<UserDto> updateCustomerStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String status = body != null ? body.get("status") : null;
        return ResponseEntity.ok(authService.updateUserAccountStatus(id, status));
    }

    @GetMapping("/notifications")
    public ResponseEntity<PageResponse<NotificationDto>> getAllNotifications(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        Page<Notification> notifPage = notificationService.getAllNotifications(PageResponse.toPageable(page, size));
        List<NotificationDto> notifications = notifPage.getContent()
                .stream()
                .map(NotificationDto::new)
                .collect(Collectors.toList());
        return ResponseEntity.ok(PageResponse.of(notifPage, notifications));
    }
}
