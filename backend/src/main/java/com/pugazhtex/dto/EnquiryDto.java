package com.pugazhtex.dto;

import com.pugazhtex.model.Enquiry;
import com.pugazhtex.model.EnquiryMessage;
import com.pugazhtex.model.EnquiryStatus;
import com.pugazhtex.model.Role;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class EnquiryDto {

    public static class CreateEnquiryRequest {
        @NotBlank(message = "Product ID is required")
        private String productId;

        @NotBlank(message = "Enquiry message is required")
        private String message;

        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class EnquiryReplyRequest {
        @NotBlank(message = "Reply message is required")
        private String message;

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class EnquiryMessageResponse {
        private Long id;
        private Role senderRole;
        private String senderName;
        private String message;
        private LocalDateTime createdAt;

        public EnquiryMessageResponse() {}

        public EnquiryMessageResponse(EnquiryMessage msg) {
            this.id = msg.getId();
            this.senderRole = msg.getSenderRole();
            this.senderName = msg.getSenderName();
            this.message = msg.getMessage();
            this.createdAt = msg.getCreatedAt();
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public Role getSenderRole() { return senderRole; }
        public void setSenderRole(Role senderRole) { this.senderRole = senderRole; }

        public String getSenderName() { return senderName; }
        public void setSenderName(String senderName) { this.senderName = senderName; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class EnquiryResponse {
        private Long id;
        private String enquiryReference;
        private String productId;
        private String productName;
        private String productImage;
        private Long customerId;
        private String customerName;
        private String customerPhone;
        private String customerEmail;
        private EnquiryStatus status;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private LocalDateTime lastAdminReplyAt;
        private LocalDateTime closedAt;
        private List<EnquiryMessageResponse> messages = new ArrayList<>();

        public EnquiryResponse() {}

        public EnquiryResponse(Enquiry e) {
            this(e, e.getMessages());
        }

        public EnquiryResponse(Enquiry e, List<EnquiryMessage> preloadedMessages) {
            this.id = e.getId();
            this.enquiryReference = e.getEnquiryReference();
            if (e.getProduct() != null) {
                this.productId = e.getProduct().getId();
                this.productName = e.getProduct().getName();
                this.productImage = e.getProduct().getImage();
            } else {
                this.productName = e.getProductName();
            }
            if (e.getUser() != null) {
                this.customerId = e.getUser().getId();
                this.customerName = e.getUser().getFullName();
                this.customerPhone = e.getUser().getPhone();
                this.customerEmail = e.getUser().getEmail();
            }
            this.status = e.getStatus();
            this.createdAt = e.getCreatedAt();
            this.updatedAt = e.getUpdatedAt();
            this.lastAdminReplyAt = e.getLastAdminReplyAt();
            this.closedAt = e.getClosedAt();
            if (preloadedMessages != null) {
                this.messages = preloadedMessages.stream().map(EnquiryMessageResponse::new).collect(Collectors.toList());
            }
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getEnquiryReference() { return enquiryReference; }
        public void setEnquiryReference(String enquiryReference) { this.enquiryReference = enquiryReference; }

        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }

        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }

        public String getProductImage() { return productImage; }
        public void setProductImage(String productImage) { this.productImage = productImage; }

        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long customerId) { this.customerId = customerId; }

        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }

        public String getCustomerPhone() { return customerPhone; }
        public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

        public String getCustomerEmail() { return customerEmail; }
        public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

        public EnquiryStatus getStatus() { return status; }
        public void setStatus(EnquiryStatus status) { this.status = status; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

        public LocalDateTime getLastAdminReplyAt() { return lastAdminReplyAt; }
        public void setLastAdminReplyAt(LocalDateTime lastAdminReplyAt) { this.lastAdminReplyAt = lastAdminReplyAt; }

        public LocalDateTime getClosedAt() { return closedAt; }
        public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }

        public List<EnquiryMessageResponse> getMessages() { return messages; }
        public void setMessages(List<EnquiryMessageResponse> messages) { this.messages = messages; }
    }
}
