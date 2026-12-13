package com.shipmentplatform.yourapp.pattern.observer;

import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Locale;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrackingEvent {

    private String trackingEventId;
    private String trackingNumber;
    private String eventType;
    private String subStatus;
    private String location;
    private String description;
    private Instant eventTimestamp;

    private String merchantUserId;
    private String merchantEmail;
    private String customerUserId;
    private String customerEmail;

    public String resolveEventType(Shipment shipment) {
        if (eventType != null && !eventType.isBlank()) {
            return eventType.trim().toUpperCase(Locale.ROOT);
        }
        if (shipment != null && shipment.getStatus() != null) {
            return shipment.getStatus().name();
        }
        return "TRACKING_UPDATE";
    }

    public String resolveTrackingNumber(Shipment shipment) {
        if (shipment != null && shipment.getTrackingNumber() != null && !shipment.getTrackingNumber().isBlank()) {
            return shipment.getTrackingNumber().trim();
        }
        if (trackingNumber != null && !trackingNumber.isBlank()) {
            return trackingNumber.trim();
        }
        return (shipment != null && shipment.getShipmentId() != null)
                ? "SHIPMENT-" + shipment.getShipmentId()
                : "UNKNOWN";
    }

    public static TrackingEvent of(
            String trackingNumber,
            ShipmentStatus status,
            String location,
            String description
    ) {
        return TrackingEvent.builder()
                .trackingNumber(trackingNumber)
                .eventType(status != null ? status.name() : null)
                .location(location)
                .description(description)
                .eventTimestamp(Instant.now())
                .build();
    }
}
