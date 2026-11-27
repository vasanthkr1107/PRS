package com.pugazhtex;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pugazhtex.config.JwtUtils;
import com.pugazhtex.config.ProdConfigValidator;
import com.pugazhtex.controller.GlobalExceptionHandler;
import com.pugazhtex.dto.NotificationDto;
import com.pugazhtex.model.Notification;
import com.pugazhtex.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SecurityHardeningUnitTests {

    @Test
    void prodConfigValidatorRejectsMissingOrInsecureValues() {
        String validSecret = "0123456789abcdef0123456789abcdef";

        assertThrows(IllegalStateException.class, () ->
                new ProdConfigValidator("", validSecret, "https://pugazhtex.com").validateProductionConfig());
        assertThrows(IllegalStateException.class, () ->
                new ProdConfigValidator("strongpass", "", "https://pugazhtex.com").validateProductionConfig());
        assertThrows(IllegalStateException.class, () ->
                new ProdConfigValidator("strongpass", "short-secret", "https://pugazhtex.com").validateProductionConfig());
        assertThrows(IllegalStateException.class, () ->
                new ProdConfigValidator("strongpass", validSecret, "").validateProductionConfig());
        assertThrows(IllegalStateException.class, () ->
                new ProdConfigValidator("strongpass", validSecret, "https://*.pugazhtex.com").validateProductionConfig());
        assertThrows(IllegalStateException.class, () ->
                new ProdConfigValidator("strongpass", validSecret, "http://pugazhtex.com").validateProductionConfig());

        assertDoesNotThrow(() ->
                new ProdConfigValidator("strongpass", validSecret, "https://pugazhtex.com,https://www.pugazhtex.com")
                        .validateProductionConfig());
    }

    @Test
    void jwtUtilsRejectsShortSecretWithoutZeroPadding() {
        assertThrows(IllegalArgumentException.class, () -> new JwtUtils("too-short", 3600000L));
        assertThrows(IllegalArgumentException.class, () -> new JwtUtils("   ", 3600000L));
        assertDoesNotThrow(() -> new JwtUtils("0123456789abcdef0123456789abcdef", 3600000L));
    }

    @Test
    void globalExceptionHandlerHidesInternal500MessageAndIncludesCorrelationId() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ResponseEntity<Map<String, Object>> resp =
                handler.handleGenericException(new RuntimeException("Sensitive SQL table detail xyz_secret"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, resp.getStatusCode());
        Map<String, Object> body = resp.getBody();
        assertNotNull(body);
        String correlationId = String.valueOf(body.get("correlationId"));
        String error = String.valueOf(body.get("error"));
        assertFalse(correlationId.isBlank());
        assertEquals("Something went wrong. Reference: " + correlationId, error);
        assertFalse(error.contains("Sensitive SQL"), "Internal exception message must never leak in 500 response");
    }

    @Test
    void userPasswordHashIsIgnoredInJsonSerialization() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        User user = new User();
        user.setEmail("member@example.com");
        user.setFullName("Test Member");
        user.setPhone("9876543210");
        user.setPasswordHash("$2a$10$secretbcryptvalue");

        String json = mapper.writeValueAsString(user);
        assertFalse(json.contains("passwordHash"), "passwordHash property must be @JsonIgnore");
        assertFalse(json.contains("secretbcryptvalue"), "passwordHash value must never serialize");
    }

    @Test
    void notificationDtoExcludesInternalErrorMessage() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        Notification n = new Notification("SMS", "9003728704", "Order Alert", "Order placed", "FAILED", "TWILIO", "PT-1");
        n.setErrorMessage("Internal Twilio auth failure stack detail");

        NotificationDto dto = new NotificationDto(n);
        String json = mapper.writeValueAsString(dto);
        assertTrue(json.contains("Order Alert"));
        assertFalse(json.contains("errorMessage"));
        assertFalse(json.contains("Internal Twilio auth failure"));
    }
}
