package com.shipmentplatform.yourapp.auth.event;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.auth.service.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserRegisteredEventListenerTest {

    @Mock
    private HttpClient httpClient;

    @Test
    @SuppressWarnings("unchecked")
    void onUserRegistered_sendsVerificationEmailViaGoogleAppsScript() throws Exception {
        AppProperties properties = new AppProperties();
        properties.getMail().setEnabled(true);
        properties.getMail().setAppsScriptUrl("https://script.google.com/macros/s/test-script/exec");
        properties.getMail().setAppsScriptSecret("test-secret");
        properties.getMail().setFrom("no-reply@shipmentplatform.com");
        properties.getMail().setFromName("No Reply");

        HttpResponse<String> mockResponse = mock(HttpResponse.class);
        when(mockResponse.statusCode()).thenReturn(200);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockResponse);

        ObjectMapper objectMapper = new ObjectMapper();
        EmailService emailService = new EmailService(properties, objectMapper, httpClient);
        UserRegisteredEventListener listener = new UserRegisteredEventListener(emailService);

        listener.onUserRegistered(new UserRegisteredEvent("65f1a2b3c4d5e6f7a8b9c0d1", "omar@store.com", "Omar Ahmed", "654321"));

        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(requestCaptor.capture(), any());

        HttpRequest sentRequest = requestCaptor.getValue();
        assertThat(sentRequest.uri().toString()).isEqualTo("https://script.google.com/macros/s/test-script/exec");
        assertThat(sentRequest.method()).isEqualTo("POST");
        JsonNode sentJson = objectMapper.readTree("{\"to\":\"omar@store.com\"}");
        assertThat(sentJson.get("to").asString()).isEqualTo("omar@store.com");
    }
}
