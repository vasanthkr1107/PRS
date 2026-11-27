package com.pugazhtex.service;

import com.pugazhtex.model.Notification;
import com.pugazhtex.model.Order;
import com.pugazhtex.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    @Value("${app.notification.admin-mobile:9003728704}")
    private String adminMobile;

    @Value("${app.notification.sms-provider:SYSTEM_SIMULATED}")
    private String provider;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public void sendAdminOrderNotification(Order order) {
        try {
            int totalSarees = order.getItems() != null
                    ? order.getItems().stream().mapToInt(item -> item.getQuantity()).sum()
                    : 1;

            String deliveryLabel = "SHOWROOM_PICKUP".equalsIgnoreCase(order.getDeliveryType())
                    ? "Showroom Pickup"
                    : "Doorstep Courier Delivery";

            String message = String.format(
                    "NEW ORDER RECEIVED – PUGAZH TEX\n" +
                    "Order ID: %s\n" +
                    "Customer: %s\n" +
                    "Phone: %s\n" +
                    "Products: %d saree%s\n" +
                    "Order Amount: ₹%s\n" +
                    "Order Type: %s\n" +
                    "Please log in to the Pugazh Tex Admin Dashboard to view the complete order.",
                    order.getOrderReference(),
                    order.getCustomerName(),
                    order.getCustomerPhone(),
                    totalSarees,
                    totalSarees > 1 ? "s" : "",
                    order.getTotalAmount().toPlainString(),
                    deliveryLabel
            );

            log.info("Dispatched admin notification for orderId={} reference={}", order.getId(), order.getOrderReference());
            log.debug("Notification payload prepared for orderId={} type={}", order.getId(), deliveryLabel);

            Notification notification = new Notification(
                    "ORDER_ADMIN_MOBILE",
                    adminMobile,
                    "New Order Received: " + order.getOrderReference(),
                    message,
                    "SENT",
                    provider,
                    order.getOrderReference()
            );

            notificationRepository.save(notification);

        } catch (Exception e) {
            log.error("Failed to record order notification for orderId={}: {}", order != null ? order.getId() : null, e.getMessage(), e);
            // Non-blocking: order creation in MySQL must not fail if notification service encounters an issue
        }
    }

    @Transactional(readOnly = true)
    public List<Notification> getAllNotifications() {
        return notificationRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Page<Notification> getAllNotifications(Pageable pageable) {
        return notificationRepository.findAllByOrderByCreatedAtDesc(pageable);
    }
}
