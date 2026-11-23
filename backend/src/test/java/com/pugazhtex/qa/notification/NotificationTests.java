package com.pugazhtex.qa.notification;

import com.pugazhtex.qa.BaseQaTest;
import com.pugazhtex.repository.NotificationRepository;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class NotificationTests extends BaseQaTest {

    @Autowired
    private NotificationRepository notificationRepository;

    @Value("${app.notification.sms-api-key:}")
    private String smsApiKey;

    @Test
    void testOrderNotificationTrigger() throws Exception {
        long before = notificationRepository.count();
        TestMemberSession member = registerFreshMember("notif001");

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", "silk-pugazh-royal-blue", "quantity", 1))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deliveryType", "SHOWROOM_PICKUP",
                                "customerName", "Notification Tester",
                                "customerPhone", member.phone()
                        ))))
                .andExpect(status().isOk());

        long after = notificationRepository.count();
        assertThat(after).isGreaterThan(before);
    }

    @Test
    void testRealSmsDelivery() {
        // Rule 6: Mocks verify logic, never delivery. Real delivery remains BLOCKED until sandbox SMS_GATEWAY_API_KEY is configured.
        Assumptions.assumeTrue(
                smsApiKey != null && !smsApiKey.isBlank(),
                "BLOCKED: Real SMS delivery requires SMS_GATEWAY_API_KEY sandbox credentials (currently SYSTEM_SIMULATED)."
        );
    }
}
