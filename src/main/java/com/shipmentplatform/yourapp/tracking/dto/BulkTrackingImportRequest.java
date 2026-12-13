package com.shipmentplatform.yourapp.tracking.dto;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record BulkTrackingImportRequest(
        @NotEmpty(message = "events list must not be empty")
        @Valid
        List<BulkTrackingEventItem> events
) {
    public record BulkTrackingEventItem(
            @NotBlank(message = "trackingNumber is required")
            String trackingNumber,

            @NotNull(message = "eventType is required")
            ShipmentStatus eventType,

            @Size(max = 100)
            String subStatus,

            @Size(max = 200)
            String location,

            @Size(max = 500)
            String description,

            Instant eventTimestamp
    ) {
    }
}
