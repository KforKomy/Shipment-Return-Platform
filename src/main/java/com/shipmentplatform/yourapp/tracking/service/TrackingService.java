package com.shipmentplatform.yourapp.tracking.service;

import com.shipmentplatform.yourapp.tracking.dto.BulkTrackingImportRequest;
import com.shipmentplatform.yourapp.tracking.dto.TrackingEventRequest;
import com.shipmentplatform.yourapp.tracking.dto.BulkTrackingImportResponse;
import com.shipmentplatform.yourapp.tracking.dto.BulkTrackingImportResponse.RejectedTrackingEvent;
import com.shipmentplatform.yourapp.tracking.dto.TrackingEventResponse;
import com.shipmentplatform.yourapp.tracking.dto.TrackingTimelineResponse;
import com.shipmentplatform.yourapp.tracking.dto.TrackingTimelineResponse.TimelineItem;
import com.shipmentplatform.yourapp.common.web.NotFoundException;
import com.shipmentplatform.yourapp.tracking.model.TrackingEventRecord;
import com.shipmentplatform.yourapp.pattern.observer.TrackingEvent;
import com.shipmentplatform.yourapp.pattern.observer.TrackingEventPublisher;
import com.shipmentplatform.yourapp.pattern.state.ShipmentStateContext;
import com.shipmentplatform.yourapp.tracking.repository.TrackingEventRecordRepository;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import com.shipmentplatform.yourapp.shipment.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TrackingService {

    private final ShipmentRepository shipmentRepository;
    private final TrackingEventRecordRepository trackingEventRecordRepository;
    private final ShipmentStateContext shipmentStateContext;
    private final TrackingEventPublisher trackingEventPublisher;

    public TrackingEventResponse recordSingleEvent(String trackingNumber, TrackingEventRequest request) {
        String normalizedTracking = trackingNumber.trim();
        Shipment shipment = shipmentRepository.findByTrackingNumber(normalizedTracking)
                .orElseThrow(() -> new NotFoundException("Shipment not found for trackingNumber: " + normalizedTracking));

        Instant timestamp = request.eventTimestamp() != null ? request.eventTimestamp() : Instant.now();
        ShipmentStatus newStatus = shipmentStateContext.transition(shipment, request.eventType(), timestamp);
        shipment.setUpdatedAt(Instant.now());
        Shipment savedShipment = shipmentRepository.save(shipment);

        TrackingEventRecord record = trackingEventRecordRepository.save(TrackingEventRecord.builder()
                .shipmentId(savedShipment.getShipmentId())
                .trackingNumber(normalizedTracking)
                .eventType(newStatus.name())
                .subStatus(trimOrNull(request.subStatus()))
                .location(trimOrNull(request.location()))
                .description(trimOrNull(request.description()))
                .eventTimestamp(timestamp)
                .build());

        TrackingEvent observerEvent = TrackingEvent.builder()
                .trackingEventId(record.getId())
                .trackingNumber(normalizedTracking)
                .eventType(newStatus.name())
                .subStatus(record.getSubStatus())
                .location(record.getLocation())
                .description(record.getDescription())
                .eventTimestamp(timestamp)
                .merchantEmail(savedShipment.getCreatedBy())
                .build();
        trackingEventPublisher.notifyObservers(savedShipment, observerEvent);

        return TrackingEventResponse.from(record, newStatus);
    }

    public BulkTrackingImportResponse importEvents(BulkTrackingImportRequest request) {
        List<TrackingEventResponse> imported = new ArrayList<>();
        List<RejectedTrackingEvent> rejected = new ArrayList<>();

        for (BulkTrackingImportRequest.BulkTrackingEventItem item : request.events()) {
            try {
                TrackingEventRequest singleReq = new TrackingEventRequest(
                        item.eventType(),
                        item.subStatus(),
                        item.location(),
                        item.description(),
                        item.eventTimestamp()
                );
                imported.add(recordSingleEvent(item.trackingNumber(), singleReq));
            } catch (Exception ex) {
                rejected.add(new RejectedTrackingEvent(
                        item.trackingNumber(),
                        item.eventType() != null ? item.eventType().name() : null,
                        ex.getMessage()
                ));
            }
        }

        return new BulkTrackingImportResponse(
                request.events().size(),
                imported.size(),
                rejected.size(),
                imported,
                rejected
        );
    }

    public TrackingTimelineResponse getTimeline(String trackingNumber) {
        String normalizedTracking = trackingNumber.trim();
        Shipment shipment = shipmentRepository.findByTrackingNumber(normalizedTracking)
                .orElseThrow(() -> new NotFoundException("Shipment not found for trackingNumber: " + normalizedTracking));

        List<TrackingEventRecord> records =
                trackingEventRecordRepository.findByTrackingNumberOrderByEventTimestampAsc(normalizedTracking);

        List<TimelineItem> timeline = records.stream()
                .map(TimelineItem::from)
                .toList();

        boolean hasException = shipment.getStatus() == ShipmentStatus.EXCEPTION
                || records.stream().anyMatch(r -> ShipmentStatus.EXCEPTION.name().equals(r.getEventType()));

        return new TrackingTimelineResponse(
                normalizedTracking,
                shipment.getStatus(),
                hasException,
                timeline
        );
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
