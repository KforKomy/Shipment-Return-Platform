package com.shipmentplatform.yourapp.pattern.observer;

import com.shipmentplatform.yourapp.notification.model.Notification;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.notification.repository.NotificationRepository;
import com.shipmentplatform.yourapp.auth.repository.UserRepository;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InAppNotificationObserverTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    private InAppNotificationObserver observer;

    @BeforeEach
    void setUp() {
        NotificationRecipientResolver resolver = new NotificationRecipientResolver(userRepository);
        observer = new InAppNotificationObserver(notificationRepository, resolver);
    }

    @Test
    void onTrackingEvent_persistsInAppNotificationsForMerchantAndCustomer() {
        Shipment shipment = Shipment.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-884120")
                .carrierCode("DHL_SIM")
                .status(ShipmentStatus.IN_TRANSIT)
                .createdBy("merchant-1")
                .build();

        TrackingEvent event = TrackingEvent.builder()
                .trackingEventId("evt-10")
                .trackingNumber("TRK-DHL-884120")
                .eventType("IN_TRANSIT")
                .location("Alexandria Hub")
                .description("Departed sorting facility")
                .eventTimestamp(Instant.parse("2026-12-05T10:00:00Z"))
                .customerUserId("customer-1")
                .build();

        when(userRepository.findById("merchant-1")).thenReturn(Optional.of(
                User.builder().userId("merchant-1").email("omar@store.com").role(Role.MERCHANT).build()
        ));
        when(userRepository.findById("customer-1")).thenReturn(Optional.of(
                User.builder().userId("customer-1").email("customer@mail.com").role(Role.CUSTOMER).build()
        ));

        observer.onTrackingEvent(shipment, event);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Notification>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());

        List<Notification> saved = captor.getValue();
        assertThat(saved).hasSize(2);
        assertThat(saved).extracting(Notification::getRecipientUserId)
                .containsExactlyInAnyOrder("merchant-1", "customer-1");
        assertThat(saved).allSatisfy(notification -> {
            assertThat(notification.getShipmentId()).isEqualTo(5001L);
            assertThat(notification.getTrackingNumber()).isEqualTo("TRK-DHL-884120");
            assertThat(notification.getTrackingEventId()).isEqualTo("evt-10");
            assertThat(notification.getEventType()).isEqualTo("IN_TRANSIT");
            assertThat(notification.getTitle()).contains("IN_TRANSIT").contains("TRK-DHL-884120");
            assertThat(notification.getMessage()).contains("Alexandria Hub").contains("Departed sorting facility");
            assertThat(notification.isRead()).isFalse();
            assertThat(notification.getCreatedAt()).isNotNull();
        });
    }

    @Test
    void onTrackingEvent_handlesExceptionEventsWithAlertTitleAndSubStatus() {
        Shipment shipment = Shipment.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-884120")
                .carrierCode("DHL_SIM")
                .status(ShipmentStatus.EXCEPTION)
                .createdBy("merchant-1")
                .build();

        TrackingEvent exceptionEvent = TrackingEvent.builder()
                .trackingEventId("evt-99")
                .trackingNumber("TRK-DHL-884120")
                .eventType("EXCEPTION")
                .subStatus("ADDRESS_INCOMPLETE")
                .location("Cairo Sorting Hub")
                .description("Recipient apartment number missing")
                .eventTimestamp(Instant.parse("2026-12-05T14:30:00Z"))
                .build();

        when(userRepository.findById("merchant-1")).thenReturn(Optional.of(
                User.builder().userId("merchant-1").email("omar@store.com").role(Role.MERCHANT).build()
        ));

        observer.onTrackingEvent(shipment, exceptionEvent);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Notification>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());

        Notification notification = captor.getValue().getFirst();
        assertThat(notification.getEventType()).isEqualTo("EXCEPTION");
        assertThat(notification.getSubStatus()).isEqualTo("ADDRESS_INCOMPLETE");
        assertThat(notification.getTitle()).isEqualTo("Delivery Exception: TRK-DHL-884120 (ADDRESS_INCOMPLETE)");
        assertThat(notification.getMessage())
                .contains("delivery exception")
                .contains("ADDRESS_INCOMPLETE")
                .contains("Cairo Sorting Hub")
                .contains("Recipient apartment number missing");
        assertThat(notification.isRead()).isFalse();
    }

    @Test
    void onTrackingEvent_skipsPersistenceWhenNoRecipientsResolvable() {
        Shipment shipment = Shipment.builder()
                .shipmentId(5002L)
                .trackingNumber("TRK-DHL-999")
                .status(ShipmentStatus.IN_TRANSIT)
                .build();

        TrackingEvent event = TrackingEvent.of(
                "TRK-DHL-999",
                ShipmentStatus.IN_TRANSIT,
                "Hub",
                "In transit"
        );

        observer.onTrackingEvent(shipment, event);

        verify(notificationRepository, never()).saveAll(anyList());
    }
}
