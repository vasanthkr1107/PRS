package com.pugazhtex.controller;

import com.pugazhtex.dto.EnquiryDto.*;
import com.pugazhtex.model.EnquiryStatus;
import com.pugazhtex.model.Role;
import com.pugazhtex.service.EnquiryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<List<EnquiryResponse>> getMyEnquiries(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(enquiryService.getMyEnquiries(userId));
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
    @GetMapping("/api/admin/enquiries")
    public ResponseEntity<List<EnquiryResponse>> getAllEnquiries(
            @RequestParam(required = false) EnquiryStatus status) {
        return ResponseEntity.ok(enquiryService.getAllEnquiries(status));
    }

    @GetMapping("/api/admin/enquiries/{id}")
    public ResponseEntity<EnquiryResponse> getAdminEnquiryById(@PathVariable Long id) {
        return ResponseEntity.ok(enquiryService.getAdminEnquiryById(id));
    }

    @PostMapping("/api/admin/enquiries/{id}/reply")
    public ResponseEntity<EnquiryResponse> adminReply(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody EnquiryReplyRequest req) {
        Long adminUserId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(enquiryService.adminReply(id, adminUserId, req));
    }

    @PutMapping("/api/admin/enquiries/{id}/status")
    public ResponseEntity<EnquiryResponse> updateEnquiryStatusPut(
            @PathVariable Long id,
            @RequestParam(required = false) String status,
            @RequestBody(required = false) Map<String, String> body) {
        return ResponseEntity.ok(enquiryService.rejectManualStatusChange(id));
    }

    @PatchMapping("/api/admin/enquiries/{id}/status")
    public ResponseEntity<EnquiryResponse> updateEnquiryStatusPatch(
            @PathVariable Long id,
            @RequestParam(required = false) String status,
            @RequestBody(required = false) Map<String, String> body) {
        return ResponseEntity.ok(enquiryService.rejectManualStatusChange(id));
    }
}
