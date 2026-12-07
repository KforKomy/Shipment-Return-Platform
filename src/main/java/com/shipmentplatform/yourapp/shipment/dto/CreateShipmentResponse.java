package com.shipmentplatform.yourapp.shipment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Response payload for {@code POST /api/v1/shipments} (Section 3.1).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateShipmentResponse {

    private Long shipmentId;
    private String trackingNumber;
    private ShipmentStatus status;
    private BigDecimal totalWeightKg;
    private BigDecimal totalCost;

    @JsonProperty("isConsolidated")
    private boolean isConsolidated;
}
