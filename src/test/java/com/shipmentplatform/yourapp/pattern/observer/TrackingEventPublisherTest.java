package com.shipmentplatform.yourapp.pattern.observer;

import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TrackingEventPublisherTest {

    @Mock
    private TrackingObserver firstObserver;

    @Mock
    private TrackingObserver secondObserver;

    private TrackingEventPublisher publisher;
    private Shipment sampleShipment;

    @BeforeEach
    void setUp() {
        publisher = new TrackingEventPublisher();
        sampleShipment = Shipment.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-884120")
                .carrierCode("DHL_SIM")
                .serviceCode("EXPRESS_NEXT_DAY")
                .status(ShipmentStatus.IN_TRANSIT)
                .merchantId(101L)
                .createdBy("user-merchant-1")
                .build();
    }

    @Test
    void registerObserver_addsObserverOnceWithoutDuplicates() {
        publisher.registerObserver(firstObserver);
        publisher.registerObserver(firstObserver);
        publisher.registerObserver(secondObserver);

        List<TrackingObserver> registered = publisher.getRegisteredObservers();
        assertThat(registered).containsExactly(firstObserver, secondObserver);
    }

    @Test
    void registerObserver_nullThrowsIllegalArgumentException() {
        assertThatThrownBy(() -> publisher.registerObserver(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Observer must not be null");
    }

    @Test
    void unregisterObserver_removesObserverAndPreventsNotifications() {
        publisher.registerObserver(firstObserver);
        publisher.registerObserver(secondObserver);
        publisher.removeObserver(firstObserver);

        TrackingEvent event = TrackingEvent.of(
                "TRK-DHL-884120",
                ShipmentStatus.IN_TRANSIT,
                "Alexandria Hub",
                "Departed sorting facility"
        );

        publisher.notifyObservers(sampleShipment, event);

        verify(firstObserver, never()).onTrackingEvent(sampleShipment, event);
        verify(secondObserver, times(1)).onTrackingEvent(sampleShipment, event);
    }

    @Test
    void notifyObservers_notifiesAllRegisteredObservers() {
        TrackingEventPublisher springPublisher = new TrackingEventPublisher(List.of(firstObserver, secondObserver));

        TrackingEvent event = TrackingEvent.of(
                "TRK-DHL-884120",
                ShipmentStatus.OUT_FOR_DELIVERY,
                "Cairo Hub",
                "With courier for final delivery"
        );

        springPublisher.notifyObservers(sampleShipment, event);

        verify(firstObserver, times(1)).onTrackingEvent(sampleShipment, event);
        verify(secondObserver, times(1)).onTrackingEvent(sampleShipment, event);
    }

    @Test
    void notifyObservers_handlesExceptionTrackingEvents() {
        publisher.registerObserver(firstObserver);
        publisher.registerObserver(secondObserver);
        sampleShipment.setStatus(ShipmentStatus.EXCEPTION);

        TrackingEvent exceptionEvent = TrackingEvent.builder()
                .trackingEventId("evt-99")
                .trackingNumber("TRK-DHL-884120")
                .eventType("EXCEPTION")
                .subStatus("ADDRESS_INCOMPLETE")
                .location("Cairo Sorting Hub")
                .description("Recipient apartment number missing")
                .eventTimestamp(Instant.parse("2026-12-05T14:30:00Z"))
                .build();

        publisher.notifyObservers(sampleShipment, exceptionEvent);

        verify(firstObserver).onTrackingEvent(sampleShipment, exceptionEvent);
        verify(secondObserver).onTrackingEvent(sampleShipment, exceptionEvent);
    }

    @Test
    void notifyObservers_oneObserverFailureDoesNotPreventOtherObserversFromBeingNotified() {
        publisher.registerObserver(firstObserver);
        publisher.registerObserver(secondObserver);

        TrackingEvent event = TrackingEvent.of(
                "TRK-DHL-884120",
                ShipmentStatus.EXCEPTION,
                "Cairo Hub",
                "Customs hold"
        );

        doThrow(new RuntimeException("Simulated database outage"))
                .when(firstObserver).onTrackingEvent(sampleShipment, event);

        publisher.notifyObservers(sampleShipment, event);

        verify(firstObserver).onTrackingEvent(sampleShipment, event);
        verify(secondObserver).onTrackingEvent(sampleShipment, event);
    }
}
