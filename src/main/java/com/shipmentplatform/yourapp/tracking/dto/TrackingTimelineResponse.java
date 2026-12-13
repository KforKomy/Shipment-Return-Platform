package com.shipmentplatform.yourapp.tracking.dto;

import com.shipmentplatform.yourapp.tracking.model.TrackingEventRecord;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.time.Instant;
import java.util.List;

public record TrackingTimelineResponse(
        String trackingNumber,
        ShipmentStatus currentState,
        boolean hasException,
        List<TimelineItem> timeline
) {
    public record TimelineItem(
            String eventType,
            String subStatus,
            String location,
            String description,
            Instant timestamp
    ) {
        public static TimelineItem from(TrackingEventRecord record) {
            return new TimelineItem(
                    record.getEventType(),
                    record.getSubStatus(),
                    record.getLocation(),
                    record.getDescription(),
                    record.getEventTimestamp()
            );
        }
    }
}
