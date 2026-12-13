package com.shipmentplatform.yourapp.auth.service;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.common.web.BadRequestException;
import com.shipmentplatform.yourapp.common.web.UnauthorizedException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class GoogleTokenVerifierService {

    private static final String TOKENINFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token=";

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GoogleTokenVerifierService(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public GoogleUserInfo verifyIdToken(String idToken) {
        String configuredClientId = appProperties.getGoogle().getClientId();
        if (configuredClientId == null || configuredClientId.isBlank()) {
            throw new BadRequestException("Google Sign-In is not configured");
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(TOKENINFO_URL + URLEncoder.encode(idToken, StandardCharsets.UTF_8)))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new UnauthorizedException("Invalid Google ID token");
            }

            JsonNode payload = objectMapper.readTree(response.body());
            String audience = payload.path("aud").asString("");
            boolean emailVerified = "true".equalsIgnoreCase(payload.path("email_verified").asString("false"));
            String email = payload.path("email").asString("");
            String name = payload.path("name").asString("Google User");

            if (!configuredClientId.equals(audience) || !emailVerified || email.isBlank()) {
                throw new UnauthorizedException("Invalid Google ID token");
            }

            return new GoogleUserInfo(email, name);
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new UnauthorizedException("Failed to verify Google ID token");
        }
    }

    public record GoogleUserInfo(String email, String fullName) {
    }
}
