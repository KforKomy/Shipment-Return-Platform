package com.shipmentplatform.yourapp.tracking.dto;

import java.util.List;

public record BulkTrackingImportResponse(
        int totalReceived,
        int importedCount,
        int rejectedCount,
        List<TrackingEventResponse> importedEvents,
        List<RejectedTrackingEvent> rejectedEvents
) {
    public record RejectedTrackingEvent(
            String trackingNumber,
            String eventType,
            String reason
    ) {
    }
}
