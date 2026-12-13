package com.shipmentplatform.yourapp.tracking.dto;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record TrackingEventRequest(
        @NotNull(message = "eventType is required")
        ShipmentStatus eventType,

        @Size(max = 100, message = "subStatus must be at most 100 characters")
        String subStatus,

        @Size(max = 200, message = "location must be at most 200 characters")
        String location,

        @Size(max = 500, message = "description must be at most 500 characters")
        String description,

        Instant eventTimestamp
) {
}
