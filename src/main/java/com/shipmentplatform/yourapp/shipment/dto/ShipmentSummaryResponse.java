package com.shipmentplatform.yourapp.shipment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Summary item returned in {@code GET /api/v1/shipments} (Section 3.3).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentSummaryResponse {

    private Long shipmentId;
    private String trackingNumber;
    private String bundleName;
    private String carrierCode;
    private String serviceCode;
    private ShipmentStatus status;
    private BigDecimal totalWeightKg;
    private BigDecimal totalCost;
    private String currency;

    @JsonProperty("isConsolidated")
    private boolean isConsolidated;

    private Instant createdAt;
}
