package com.shipmentplatform.yourapp.auth.service;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@Slf4j
@Service
public class EmailService {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Autowired
    public EmailService(AppProperties appProperties, ObjectMapper objectMapper) {
        this(
                appProperties,
                objectMapper,
                HttpClient.newBuilder()
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .connectTimeout(Duration.ofSeconds(10))
                        .build()
        );
    }

    public EmailService(AppProperties appProperties, ObjectMapper objectMapper, HttpClient httpClient) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    public void sendVerificationEmail(String toEmail, String fullName, String verificationCode) {
        String subject = "Verify your email address";
        String body = """
                Hello %s,

                Your email verification code is: %s

                This code expires in 15 minutes. If you did not create an account, please ignore this email.
                """.formatted(fullName, verificationCode);

        sendViaAppsScript(toEmail, subject, body);
    }

    public void sendPasswordResetEmail(String toEmail, String fullName, String resetToken) {
        String resetLink = appProperties.getMail().getFrontendResetUrl() + "?token=" + resetToken;
        String subject = "Reset your password";
        String body = """
                Hello %s,

                Use the link below to reset your password (expires in 15 minutes):
                %s

                If you did not request a password reset, please ignore this email.
                """.formatted(fullName, resetLink);

        sendViaAppsScript(toEmail, subject, body);
    }

    private void sendViaAppsScript(String toEmail, String subject, String body) {
        AppProperties.Mail mailConfig = appProperties.getMail();
        if (!mailConfig.isEnabled()) {
            log.info("Mail delivery is disabled (app.mail.enabled=false); skipping email send for user={}", toEmail);
            return;
        }

        if (mailConfig.getAppsScriptUrl() == null || mailConfig.getAppsScriptUrl().isBlank()) {
            throw new MailSendException("Google Apps Script URL is not configured");
        }

        try {
            Map<String, String> payload = Map.of(
                    "secret", mailConfig.getAppsScriptSecret(),
                    "to", toEmail,
                    "subject", subject,
                    "body", body,
                    "textBody", body,
                    "htmlBody", toHtmlBody(body),
                    "fromAddress", mailConfig.getFrom(),
                    "fromName", mailConfig.getFromName()
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(mailConfig.getAppsScriptUrl()))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new MailSendException("Google Apps Script returned HTTP " + response.statusCode());
            }
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new MailSendException("Failed to send email via Google Apps Script", ex);
        }
    }

    private String toHtmlBody(String textBody) {
        String escaped = textBody
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
        return "<div style=\"font-family: Arial, sans-serif; line-height: 1.5;\">"
                + escaped.replace("\r\n", "\n").replace("\n", "<br>")
                + "</div>";
    }
}
