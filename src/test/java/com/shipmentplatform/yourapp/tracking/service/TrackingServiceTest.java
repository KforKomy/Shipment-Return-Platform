package com.shipmentplatform.yourapp.tracking.service;

import com.shipmentplatform.yourapp.tracking.dto.BulkTrackingImportRequest;
import com.shipmentplatform.yourapp.tracking.dto.BulkTrackingImportRequest.BulkTrackingEventItem;
import com.shipmentplatform.yourapp.tracking.dto.TrackingEventRequest;
import com.shipmentplatform.yourapp.tracking.dto.BulkTrackingImportResponse;
import com.shipmentplatform.yourapp.tracking.dto.TrackingEventResponse;
import com.shipmentplatform.yourapp.tracking.dto.TrackingTimelineResponse;
import com.shipmentplatform.yourapp.common.web.ConflictException;
import com.shipmentplatform.yourapp.tracking.model.TrackingEventRecord;
import com.shipmentplatform.yourapp.pattern.observer.TrackingEventPublisher;
import com.shipmentplatform.yourapp.pattern.state.ShipmentStateContext;
import com.shipmentplatform.yourapp.tracking.repository.TrackingEventRecordRepository;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import com.shipmentplatform.yourapp.shipment.repository.ShipmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrackingServiceTest {

    @Mock
    private ShipmentRepository shipmentRepository;
    @Mock
    private TrackingEventRecordRepository trackingEventRecordRepository;
    @Mock
    private TrackingEventPublisher trackingEventPublisher;

    private TrackingService trackingService;

    @BeforeEach
    void setUp() {
        trackingService = new TrackingService(
                shipmentRepository,
                trackingEventRecordRepository,
                new ShipmentStateContext(),
                trackingEventPublisher
        );
    }

    @Test
    void recordSingleEvent_validTransition_updatesStateAndNotifiesObservers() {
        Shipment shipment = Shipment.builder()
                .shipmentId(10L)
                .trackingNumber("TRK-DHL-100")
                .status(ShipmentStatus.CREATED)
                .createdBy("merchant@store.com")
                .build();

        when(shipmentRepository.findByTrackingNumber("TRK-DHL-100")).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(trackingEventRecordRepository.save(any(TrackingEventRecord.class))).thenAnswer(inv -> {
            TrackingEventRecord r = inv.getArgument(0);
            r.setId("evt-1");
            return r;
        });

        TrackingEventResponse response = trackingService.recordSingleEvent(
                "TRK-DHL-100",
                new TrackingEventRequest(ShipmentStatus.EXCEPTION, "ADDRESS_INCOMPLETE", "Cairo Hub", "Missing apt", Instant.now())
        );

        assertThat(response.currentState()).isEqualTo(ShipmentStatus.EXCEPTION);
        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.EXCEPTION);
        verify(trackingEventPublisher).notifyObservers(any(), any());
    }

    @Test
    void recordSingleEvent_deliveredToInTransit_throws409Conflict() {
        Shipment shipment = Shipment.builder()
                .shipmentId(10L)
                .trackingNumber("TRK-DHL-100")
                .status(ShipmentStatus.DELIVERED)
                .build();

        when(shipmentRepository.findByTrackingNumber("TRK-DHL-100")).thenReturn(Optional.of(shipment));

        assertThatThrownBy(() -> trackingService.recordSingleEvent(
                "TRK-DHL-100",
                new TrackingEventRequest(ShipmentStatus.IN_TRANSIT, null, "Hub", "Moved", Instant.now())
        )).isInstanceOf(ConflictException.class);
    }

    @Test
    void importEvents_separatesImportedAndRejected() {
        Shipment valid = Shipment.builder()
                .shipmentId(10L).trackingNumber("TRK-1").status(ShipmentStatus.CREATED).build();
        Shipment delivered = Shipment.builder()
                .shipmentId(11L).trackingNumber("TRK-2").status(ShipmentStatus.DELIVERED).build();

        when(shipmentRepository.findByTrackingNumber("TRK-1")).thenReturn(Optional.of(valid));
        when(shipmentRepository.findByTrackingNumber("TRK-2")).thenReturn(Optional.of(delivered));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(trackingEventRecordRepository.save(any(TrackingEventRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        BulkTrackingImportResponse result = trackingService.importEvents(new BulkTrackingImportRequest(List.of(
                new BulkTrackingEventItem("TRK-1", ShipmentStatus.IN_TRANSIT, null, "Alexandria", "Departed", Instant.now()),
                new BulkTrackingEventItem("TRK-2", ShipmentStatus.IN_TRANSIT, null, "Giza", "Invalid", Instant.now())
        )));

        assertThat(result.totalReceived()).isEqualTo(2);
        assertThat(result.importedCount()).isEqualTo(1);
        assertThat(result.rejectedCount()).isEqualTo(1);
    }

    @Test
    void getTimeline_returnsChronologicalEventsAndExceptionFlag() {
        Shipment shipment = Shipment.builder()
                .shipmentId(10L).trackingNumber("TRK-1").status(ShipmentStatus.EXCEPTION).build();
        TrackingEventRecord r1 = TrackingEventRecord.builder()
                .trackingNumber("TRK-1").eventType("LABEL_CREATED").location("Cairo")
                .eventTimestamp(Instant.parse("2026-12-04T18:15:00Z")).build();
        TrackingEventRecord r2 = TrackingEventRecord.builder()
                .trackingNumber("TRK-1").eventType("EXCEPTION").location("Cairo Hub")
                .eventTimestamp(Instant.parse("2026-12-05T14:30:00Z")).build();

        when(shipmentRepository.findByTrackingNumber("TRK-1")).thenReturn(Optional.of(shipment));
        when(trackingEventRecordRepository.findByTrackingNumberOrderByEventTimestampAsc("TRK-1"))
                .thenReturn(List.of(r1, r2));

        TrackingTimelineResponse timeline = trackingService.getTimeline("TRK-1");

        assertThat(timeline.currentState()).isEqualTo(ShipmentStatus.EXCEPTION);
        assertThat(timeline.hasException()).isTrue();
        assertThat(timeline.timeline()).hasSize(2);
    }
}
