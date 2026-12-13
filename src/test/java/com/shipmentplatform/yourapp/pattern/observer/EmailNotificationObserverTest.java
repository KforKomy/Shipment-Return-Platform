package com.shipmentplatform.yourapp.pattern.observer;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.auth.repository.UserRepository;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailNotificationObserverTest {

    @Mock
    private UserRepository userRepository;

    private EmailNotificationObserver observer;
    private Logger observerLogger;
    private ListAppender<ILoggingEvent> logAppender;

    @BeforeEach
    void setUp() {
        NotificationRecipientResolver resolver = new NotificationRecipientResolver(userRepository);
        observer = new EmailNotificationObserver(resolver);

        observerLogger = (Logger) LoggerFactory.getLogger(EmailNotificationObserver.class);
        logAppender = new ListAppender<>();
        logAppender.start();
        observerLogger.addAppender(logAppender);
    }

    @AfterEach
    void tearDown() {
        observerLogger.detachAppender(logAppender);
    }

    @Test
    void onTrackingEvent_logsSimulatedEmailDispatchWithSubjectAndMessage() {
        Shipment shipment = Shipment.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-884120")
                .carrierCode("DHL_SIM")
                .status(ShipmentStatus.DELIVERED)
                .createdBy("merchant-1")
                .build();

        TrackingEvent event = TrackingEvent.builder()
                .trackingEventId("evt-20")
                .trackingNumber("TRK-DHL-884120")
                .eventType("DELIVERED")
                .location("Giza")
                .description("Signed by recipient")
                .eventTimestamp(Instant.parse("2026-12-05T11:15:00Z"))
                .customerEmail("customer@mail.com")
                .build();

        when(userRepository.findById("merchant-1")).thenReturn(Optional.of(
                User.builder().userId("merchant-1").email("omar@store.com").role(Role.MERCHANT).build()
        ));

        observer.onTrackingEvent(shipment, event);

        assertThat(logAppender.list)
                .filteredOn(entry -> entry.getLevel() == Level.INFO)
                .hasSize(2)
                .extracting(ILoggingEvent::getFormattedMessage)
                .anySatisfy(msg -> assertThat(msg)
                        .contains("omar@store.com")
                        .contains("Tracking Update (DELIVERED)")
                        .contains("TRK-DHL-884120")
                        .contains("Signed by recipient"))
                .anySatisfy(msg -> assertThat(msg)
                        .contains("customer@mail.com")
                        .contains("TRK-DHL-884120"));
    }

    @Test
    void onTrackingEvent_logsActionRequiredSubjectForExceptionEvent() {
        Shipment shipment = Shipment.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-884120")
                .carrierCode("DHL_SIM")
                .status(ShipmentStatus.EXCEPTION)
                .build();

        TrackingEvent exceptionEvent = TrackingEvent.builder()
                .trackingNumber("TRK-DHL-884120")
                .eventType("EXCEPTION")
                .subStatus("ADDRESS_INCOMPLETE")
                .location("Cairo Sorting Hub")
                .description("Recipient apartment number missing")
                .customerEmail("customer@mail.com")
                .build();

        observer.onTrackingEvent(shipment, exceptionEvent);

        assertThat(logAppender.list)
                .filteredOn(entry -> entry.getLevel() == Level.INFO)
                .singleElement()
                .satisfies(entry -> assertThat(entry.getFormattedMessage())
                        .contains("customer@mail.com")
                        .contains("[Action Required] Delivery Exception for Shipment TRK-DHL-884120")
                        .contains("ADDRESS_INCOMPLETE"));
    }

    @Test
    void onTrackingEvent_handlesMissingRecipientEmailSafely() {
        Shipment shipment = Shipment.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-884120")
                .status(ShipmentStatus.IN_TRANSIT)
                .createdBy("user-without-email")
                .build();

        TrackingEvent event = TrackingEvent.of(
                "TRK-DHL-884120",
                ShipmentStatus.IN_TRANSIT,
                "Cairo Hub",
                "In transit"
        );

        when(userRepository.findById("user-without-email")).thenReturn(Optional.of(
                User.builder().userId("user-without-email").email("   ").role(Role.CUSTOMER).build()
        ));

        assertThatCode(() -> observer.onTrackingEvent(shipment, event)).doesNotThrowAnyException();

        assertThat(logAppender.list)
                .filteredOn(entry -> entry.getLevel() == Level.INFO)
                .isEmpty();
        assertThat(logAppender.list)
                .filteredOn(entry -> entry.getLevel() == Level.WARN)
                .isNotEmpty()
                .anySatisfy(entry -> assertThat(entry.getFormattedMessage())
                        .contains("recipient email is missing"));
    }
}
