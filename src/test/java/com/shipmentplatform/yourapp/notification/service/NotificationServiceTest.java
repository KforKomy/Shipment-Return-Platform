package com.shipmentplatform.yourapp.notification.service;

import com.shipmentplatform.yourapp.common.PagedResponse;
import com.shipmentplatform.yourapp.notification.dto.NotificationResponse;
import com.shipmentplatform.yourapp.common.web.UnauthorizedException;
import com.shipmentplatform.yourapp.notification.model.Notification;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.notification.repository.NotificationRepository;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository);
    }

    @Test
    void getNotificationsForUser_returnsAllNotificationsForAuthenticatedUser() {
        AuthenticatedUser user = new AuthenticatedUser("user-1", "omar@store.com", Role.MERCHANT);
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));

        Notification readNotification = Notification.builder()
                .notificationId("notif-1")
                .recipientUserId("user-1")
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-884120")
                .eventType("IN_TRANSIT")
                .title("Shipment Update (IN_TRANSIT): TRK-DHL-884120")
                .message("In transit at Alexandria Hub")
                .read(true)
                .createdAt(Instant.parse("2026-12-05T10:00:00Z"))
                .build();

        Notification unreadNotification = Notification.builder()
                .notificationId("notif-2")
                .recipientUserId("user-1")
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-884120")
                .eventType("EXCEPTION")
                .subStatus("ADDRESS_INCOMPLETE")
                .title("Delivery Exception: TRK-DHL-884120 (ADDRESS_INCOMPLETE)")
                .message("Recipient apartment number missing")
                .read(false)
                .createdAt(Instant.parse("2026-12-05T14:30:00Z"))
                .build();

        when(notificationRepository.findByRecipientUserId("user-1", expectedPageable))
                .thenReturn(new PageImpl<>(List.of(unreadNotification, readNotification), expectedPageable, 2));

        PagedResponse<NotificationResponse> response = notificationService.getNotificationsForUser(user, false, 0, 10);

        assertThat(response.getItems()).hasSize(2);
        assertThat(response.getItems()).extracting(NotificationResponse::recipientUserId)
                .containsOnly("user-1");
        assertThat(response.getTotalItems()).isEqualTo(2);
        verify(notificationRepository).findByRecipientUserId("user-1", expectedPageable);
        verify(notificationRepository, never()).findByRecipientUserIdAndReadFalse(any(), any());
    }

    @Test
    void getNotificationsForUser_unreadOnlyTrue_filtersUnreadNotifications() {
        AuthenticatedUser user = new AuthenticatedUser("user-1", "omar@store.com", Role.CUSTOMER);
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));

        Notification unreadNotification = Notification.builder()
                .notificationId("notif-2")
                .recipientUserId("user-1")
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-884120")
                .eventType("EXCEPTION")
                .title("Delivery Exception: TRK-DHL-884120")
                .message("Recipient apartment number missing")
                .read(false)
                .createdAt(Instant.parse("2026-12-05T14:30:00Z"))
                .build();

        when(notificationRepository.findByRecipientUserIdAndReadFalse("user-1", expectedPageable))
                .thenReturn(new PageImpl<>(List.of(unreadNotification), expectedPageable, 1));

        PagedResponse<NotificationResponse> response = notificationService.getNotificationsForUser(user, true, 0, 10);

        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().getFirst().read()).isFalse();
        assertThat(response.getItems().getFirst().notificationId()).isEqualTo("notif-2");
        verify(notificationRepository).findByRecipientUserIdAndReadFalse("user-1", expectedPageable);
        verify(notificationRepository, never()).findByRecipientUserId(any(), any());
    }

    @Test
    void getNotificationsForUser_queriesStrictlyByCurrentUserAndNeverAnotherUser() {
        AuthenticatedUser userTwo = new AuthenticatedUser("user-2", "other@mail.com", Role.CUSTOMER);
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));

        when(notificationRepository.findByRecipientUserId("user-2", expectedPageable))
                .thenReturn(new PageImpl<>(List.of(), expectedPageable, 0));

        PagedResponse<NotificationResponse> response = notificationService.getNotificationsForUser(userTwo, false, 0, 10);

        assertThat(response.getItems()).isEmpty();
        verify(notificationRepository).findByRecipientUserId(eq("user-2"), eq(expectedPageable));
        verify(notificationRepository, never()).findByRecipientUserId(eq("user-1"), any());
    }

    @Test
    void getNotificationsForUser_missingAuthenticatedUser_throwsUnauthorized() {
        assertThatThrownBy(() -> notificationService.getNotificationsForUser(null, false, 0, 10))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> notificationService.getNotificationsForUser(
                new AuthenticatedUser("  ", "a@b.com", Role.CUSTOMER), false, 0, 10))
                .isInstanceOf(UnauthorizedException.class);
    }
}
