package com.pugazhtex.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Sends transactional emails (such as password reset links) via SMTP when configured.
 * Gracefully degrades with a warning log when SMTP env vars are unset (e.g., local dev/test).
 * Never logs raw reset tokens or SMTP credentials.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailHost;
    private final String mailUsername;
    private final String mailPassword;
    private final String mailFrom;
    private final String publicBaseUrl;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${spring.mail.password:}") String mailPassword,
            @Value("${app.mail.from:}") String mailFrom,
            @Value("${app.public-url:}") String appPublicUrl,
            @Value("${app.cors.allowed-origins:http://localhost:5173}") String allowedOrigins) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailHost = mailHost != null ? mailHost.trim() : "";
        this.mailUsername = mailUsername != null ? mailUsername.trim() : "";
        this.mailPassword = mailPassword != null ? mailPassword.trim() : "";
        this.mailFrom = (mailFrom != null && !mailFrom.isBlank()) ? mailFrom.trim() : this.mailUsername;
        this.publicBaseUrl = resolvePublicBaseUrl(appPublicUrl, allowedOrigins);
    }

    public boolean isSmtpConfigured() {
        return !mailHost.isBlank()
                && !mailUsername.isBlank()
                && !mailPassword.isBlank()
                && mailSenderProvider.getIfAvailable() != null;
    }

    public String buildPasswordResetLink(String rawToken) {
        String encodedToken = URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
        return publicBaseUrl + "/#/reset-password?token=" + encodedToken;
    }

    public boolean sendPasswordResetEmail(String toEmail, String fullName, String rawToken) {
        if (!isSmtpConfigured()) {
            log.warn("SMTP is not configured (set MAIL_HOST, MAIL_USERNAME, MAIL_PASSWORD). Skipping password reset email delivery.");
            return false;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("JavaMailSender bean unavailable. Skipping password reset email delivery.");
            return false;
        }

        String resetUrl = buildPasswordResetLink(rawToken);
        String safeName = HtmlUtils.htmlEscape(fullName != null && !fullName.isBlank() ? fullName.trim() : "Valued Customer");
        String safeUrl = HtmlUtils.htmlEscape(resetUrl);

        String htmlBody = """
                <!doctype html>
                <html>
                <body style="margin:0;padding:24px;background-color:#F8F4EC;font-family:Arial,Helvetica,sans-serif;color:#3E2723;">
                  <div style="max-width:560px;margin:0 auto;background:#FFFFFF;border:1px solid #D4AF37;border-radius:8px;overflow:hidden;">
                    <div style="background:#5B1723;padding:24px 28px;text-align:center;border-bottom:2px solid #D4AF37;">
                      <h1 style="margin:0;color:#EFE7D6;font-size:22px;letter-spacing:3px;font-family:Georgia,serif;">PUGAZH TEX</h1>
                      <p style="margin:6px 0 0;color:#D4AF37;font-size:11px;letter-spacing:2px;">SAREES TO TREASURE · CHINTHAMANIYUR</p>
                    </div>
                    <div style="padding:28px;">
                      <h2 style="margin:0 0 12px;color:#5B1723;font-size:20px;font-family:Georgia,serif;">Reset Your Password</h2>
                      <p style="margin:0 0 14px;font-size:14px;line-height:1.6;">Vanakkam %s,</p>
                      <p style="margin:0 0 20px;font-size:14px;line-height:1.6;">
                        We received a request to reset the password for your Pugazh Tex account. Click the button below to choose a new password. This link is single-use and expires in <strong>30 minutes</strong>.
                      </p>
                      <div style="text-align:center;margin:26px 0;">
                        <a href="%s" style="display:inline-block;padding:13px 28px;background-color:#5B1723;color:#EFE7D6;text-decoration:none;font-weight:700;font-size:14px;border-radius:4px;border:1px solid #D4AF37;">
                          Reset Password
                        </a>
                      </div>
                      <p style="margin:0 0 10px;font-size:12px;color:#6D4C41;line-height:1.5;">
                        If the button does not work, copy and paste this link into your browser:
                      </p>
                      <p style="margin:0 0 20px;font-size:12px;word-break:break-all;">
                        <a href="%s" style="color:#5B1723;">%s</a>
                      </p>
                      <hr style="border:none;border-top:1px solid #EDE5D8;margin:20px 0;" />
                      <p style="margin:0;font-size:12px;color:#8D6E63;line-height:1.5;">
                        If you did not request a password reset, you can safely ignore this email — your password will remain unchanged.
                      </p>
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(safeName, safeUrl, safeUrl, safeUrl);

        String plainTextBody =
                "Vanakkam " + (fullName != null && !fullName.isBlank() ? fullName.trim() : "Valued Customer") + ",\n\n" +
                "We received a request to reset your Pugazh Tex account password.\n" +
                "Open the link below within 30 minutes to set a new password:\n\n" +
                resetUrl + "\n\n" +
                "If you did not request this, you can safely ignore this email.\n\n" +
                "— Pugazh Tex Saree Boutique, Chinthamaniyur";

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(mailFrom);
            helper.setTo(toEmail);
            helper.setSubject("Reset Your Pugazh Tex Account Password");
            helper.setText(plainTextBody, htmlBody);
            mailSender.send(mimeMessage);
            log.info("Dispatched password reset email successfully.");
            return true;
        } catch (MailException | MessagingException ex) {
            log.error("Failed to send password reset email via SMTP host '{}': {}", mailHost, ex.getMessage());
            return false;
        }
    }

    private static String resolvePublicBaseUrl(String appPublicUrl, String allowedOrigins) {
        if (appPublicUrl != null && !appPublicUrl.isBlank()) {
            return stripTrailingSlash(appPublicUrl.trim());
        }
        if (allowedOrigins != null && !allowedOrigins.isBlank()) {
            for (String origin : allowedOrigins.split(",")) {
                String trimmed = origin.trim();
                if (!trimmed.isBlank() && !trimmed.contains("*")) {
                    return stripTrailingSlash(trimmed);
                }
            }
        }
        return "http://localhost:5173";
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
