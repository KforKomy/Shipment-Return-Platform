package com.shipmentplatform.yourapp.tracking.dto;

import com.shipmentplatform.yourapp.tracking.model.TrackingEventRecord;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.time.Instant;

public record TrackingEventResponse(
        String id,
        String trackingNumber,
        ShipmentStatus currentState,
        String eventType,
        String subStatus,
        String location,
        String description,
        Instant timestamp
) {
    public static TrackingEventResponse from(TrackingEventRecord record, ShipmentStatus currentState) {
        return new TrackingEventResponse(
                record.getId(),
                record.getTrackingNumber(),
                currentState,
                record.getEventType(),
                record.getSubStatus(),
                record.getLocation(),
                record.getDescription(),
                record.getEventTimestamp()
        );
    }
}
