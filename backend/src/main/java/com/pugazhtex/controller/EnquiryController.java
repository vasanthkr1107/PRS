package com.pugazhtex.controller;

import com.pugazhtex.dto.EnquiryDto.*;
import com.pugazhtex.dto.PageResponse;
import com.pugazhtex.model.EnquiryStatus;
import com.pugazhtex.model.Role;
import com.pugazhtex.service.EnquiryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class EnquiryController {

    private final EnquiryService enquiryService;

    public EnquiryController(EnquiryService enquiryService) {
        this.enquiryService = enquiryService;
    }

    // Member Enquiry Endpoints
    @PostMapping("/api/enquiries")
    public ResponseEntity<EnquiryResponse> createEnquiry(
            HttpServletRequest request,
            @Valid @RequestBody CreateEnquiryRequest req) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(enquiryService.createEnquiry(userId, req));
    }

    @GetMapping("/api/enquiries/my")
    public ResponseEntity<PageResponse<EnquiryResponse>> getMyEnquiries(
            HttpServletRequest request,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(enquiryService.getMyEnquiries(userId, PageResponse.toPageable(page, size)));
    }

    @GetMapping("/api/enquiries/{id}")
    public ResponseEntity<EnquiryResponse> getEnquiryById(
            HttpServletRequest request,
            @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        Role role = (Role) request.getAttribute("authenticatedRole");
        return ResponseEntity.ok(enquiryService.getEnquiryById(id, userId, role));
    }

    @PostMapping("/api/enquiries/{id}/messages")
    public ResponseEntity<EnquiryResponse> customerSendMessage(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody EnquiryReplyRequest req) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(enquiryService.customerSendMessage(id, userId, req));
    }

    // Admin Enquiry Endpoints
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/api/admin/enquiries")
    public ResponseEntity<PageResponse<EnquiryResponse>> getAllEnquiries(
            @RequestParam(required = false) EnquiryStatus status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ResponseEntity.ok(enquiryService.getAllEnquiries(status, PageResponse.toPageable(page, size)));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/api/admin/enquiries/{id}")
    public ResponseEntity<EnquiryResponse> getAdminEnquiryById(@PathVariable Long id) {
        return ResponseEntity.ok(enquiryService.getAdminEnquiryById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/admin/enquiries/{id}/reply")
    public ResponseEntity<EnquiryResponse> adminReply(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody EnquiryReplyRequest req) {
        Long adminUserId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(enquiryService.adminReply(id, adminUserId, req));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/admin/enquiries/{id}/status")
    public ResponseEntity<EnquiryResponse> updateEnquiryStatusPut(
            @PathVariable Long id,
            @RequestParam(required = false) String status,
            @RequestBody(required = false) Map<String, String> body) {
        return ResponseEntity.ok(enquiryService.rejectManualStatusChange(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/api/admin/enquiries/{id}/status")
    public ResponseEntity<EnquiryResponse> updateEnquiryStatusPatch(
            @PathVariable Long id,
            @RequestParam(required = false) String status,
            @RequestBody(required = false) Map<String, String> body) {
        return ResponseEntity.ok(enquiryService.rejectManualStatusChange(id));
    }
}
