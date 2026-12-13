package com.shipmentplatform.yourapp.notification.controller;

import com.shipmentplatform.yourapp.common.PagedResponse;
import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.notification.dto.NotificationResponse;
import com.shipmentplatform.yourapp.common.web.GlobalExceptionHandler;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.security.AuthRateLimitFilter;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import com.shipmentplatform.yourapp.security.JwtAuthenticationFilter;
import com.shipmentplatform.yourapp.security.JwtService;
import com.shipmentplatform.yourapp.security.SecurityConfig;
import com.shipmentplatform.yourapp.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NotificationController.class)
@Import({
        SecurityConfig.class,
        AuthRateLimitFilter.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        AppProperties.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=dGhpcy1pcy1hLXZlcnktc2VjdXJlLXRlc3Qtand0LXNlY3JldC1rZXktMzItYnl0ZXM="
})
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private NotificationService notificationService;

    private String tokenFor(Role role, String userId, String email) {
        User user = User.builder()
                .userId(userId)
                .email(email)
                .role(role)
                .build();
        return jwtService.generateAccessToken(user);
    }

    @Test
    void getNotifications_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(401));
    }

    @Test
    void getNotifications_authenticated_returnsAllUserNotifications() throws Exception {
        NotificationResponse notification = new NotificationResponse(
                "notif-1",
                "user-101",
                5001L,
                "TRK-DHL-884120",
                "evt-1",
                "IN_TRANSIT",
                null,
                "Shipment Update (IN_TRANSIT): TRK-DHL-884120",
                "Shipment TRK-DHL-884120 status updated to IN_TRANSIT at Alexandria Hub.",
                false,
                Instant.parse("2026-12-05T10:00:00Z")
        );

        PagedResponse<NotificationResponse> paged = PagedResponse.<NotificationResponse>builder()
                .items(List.of(notification))
                .page(0)
                .limit(10)
                .totalItems(1)
                .totalPages(1)
                .build();

        when(notificationService.getNotificationsForUser(any(), eq(false), eq(0), eq(10)))
                .thenReturn(paged);

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + tokenFor(Role.CUSTOMER, "user-101", "cust@mail.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.data.items[0].notificationId").value("notif-1"))
                .andExpect(jsonPath("$.data.items[0].recipientUserId").value("user-101"))
                .andExpect(jsonPath("$.data.items[0].trackingNumber").value("TRK-DHL-884120"))
                .andExpect(jsonPath("$.data.totalItems").value(1));

        ArgumentCaptor<AuthenticatedUser> userCaptor = ArgumentCaptor.forClass(AuthenticatedUser.class);
        verify(notificationService).getNotificationsForUser(userCaptor.capture(), eq(false), eq(0), eq(10));
        assertThat(userCaptor.getValue().userId()).isEqualTo("user-101");
    }

    @Test
    void getNotifications_unreadOnlyTrue_passesFilterAndIsolatesToAuthenticatedUser() throws Exception {
        NotificationResponse unreadException = new NotificationResponse(
                "notif-2",
                "user-202",
                5002L,
                "TRK-DHL-990011",
                "evt-2",
                "EXCEPTION",
                "ADDRESS_INCOMPLETE",
                "Delivery Exception: TRK-DHL-990011 (ADDRESS_INCOMPLETE)",
                "Alert: Shipment TRK-DHL-990011 encountered a delivery exception",
                false,
                Instant.parse("2026-12-05T14:30:00Z")
        );

        PagedResponse<NotificationResponse> paged = PagedResponse.<NotificationResponse>builder()
                .items(List.of(unreadException))
                .page(0)
                .limit(10)
                .totalItems(1)
                .totalPages(1)
                .build();

        when(notificationService.getNotificationsForUser(any(), eq(true), eq(0), eq(10)))
                .thenReturn(paged);

        mockMvc.perform(get("/api/v1/notifications")
                        .param("unreadOnly", "true")
                        .header("Authorization", "Bearer " + tokenFor(Role.MERCHANT, "user-202", "omar@store.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].eventType").value("EXCEPTION"))
                .andExpect(jsonPath("$.data.items[0].read").value(false))
                .andExpect(jsonPath("$.data.items[0].recipientUserId").value("user-202"));

        ArgumentCaptor<AuthenticatedUser> userCaptor = ArgumentCaptor.forClass(AuthenticatedUser.class);
        verify(notificationService).getNotificationsForUser(userCaptor.capture(), eq(true), eq(0), eq(10));
        assertThat(userCaptor.getValue().userId()).isEqualTo("user-202");
        assertThat(userCaptor.getValue().role()).isEqualTo(Role.MERCHANT);
    }
}
