package com.pugazhtex;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pugazhtex.config.JwtUtils;
import com.pugazhtex.config.ProdConfigValidator;
import com.pugazhtex.controller.GlobalExceptionHandler;
import com.pugazhtex.dto.NotificationDto;
import com.pugazhtex.model.Notification;
import com.pugazhtex.model.User;
import com.pugazhtex.service.AdminBootstrapService;
import com.pugazhtex.service.EmailService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;

import java.io.InputStream;
import java.util.Arrays;
import java.util.Map;
import java.util.Properties;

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

    @Test
    void demoMemberSeederIsDisabledInProdAndProdFlywayIncludesCleanupLocation() throws Exception {
        Profile profile = AdminBootstrapService.DemoMemberSeeder.class.getAnnotation(Profile.class);
        assertNotNull(profile, "DemoMemberSeeder must be annotated with @Profile");
        assertTrue(Arrays.asList(profile.value()).contains("!prod"), "DemoMemberSeeder must have @Profile(\"!prod\")");

        Properties prodProps = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("application-prod.properties")) {
            assertNotNull(is, "application-prod.properties must exist on classpath");
            prodProps.load(is);
        }
        assertEquals(
                "classpath:db/migration,classpath:db/prod-cleanup",
                prodProps.getProperty("spring.flyway.locations"),
                "Prod profile must include classpath:db/prod-cleanup in spring.flyway.locations"
        );

        Properties devProps = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            assertNotNull(is, "application.properties must exist on classpath");
            devProps.load(is);
        }
        String devLocations = devProps.getProperty("spring.flyway.locations", "");
        assertFalse(devLocations.contains("prod-cleanup"), "Default/dev properties must not run prod-cleanup");
    }

    @Test
    @SuppressWarnings("unchecked")
    void emailServiceSendsResetEmailWhenConfiguredAndSkipsGracefullyWhenUnconfigured() {
        ObjectProvider<JavaMailSender> emptyProvider = Mockito.mock(ObjectProvider.class);
        EmailService unconfigured = new EmailService(emptyProvider, "", "", "", "", "", "https://pugazhtex.up.railway.app");
        assertFalse(unconfigured.isSmtpConfigured());
        assertFalse(unconfigured.sendPasswordResetEmail("user@example.com", "User", "tok123"));
        assertEquals(
                "https://pugazhtex.up.railway.app/#/reset-password?token=tok123",
                unconfigured.buildPasswordResetLink("tok123")
        );

        JavaMailSender mockSender = Mockito.mock(JavaMailSender.class);
        MimeMessage mime = new MimeMessage(Session.getInstance(new Properties()));
        Mockito.when(mockSender.createMimeMessage()).thenReturn(mime);
        ObjectProvider<JavaMailSender> configuredProvider = Mockito.mock(ObjectProvider.class);
        Mockito.when(configuredProvider.getIfAvailable()).thenReturn(mockSender);

        EmailService configured = new EmailService(
                configuredProvider,
                "smtp.gmail.com",
                "boutique@gmail.com",
                "app-pass-16-chars",
                "boutique@gmail.com",
                "https://pugazhtex.com/",
                "https://pugazhtex.com"
        );
        assertTrue(configured.isSmtpConfigured());
        assertTrue(configured.sendPasswordResetEmail("member@example.com", "Priya", "raw-token-xyz"));
        Mockito.verify(mockSender, Mockito.times(1)).send(mime);
    }
}
