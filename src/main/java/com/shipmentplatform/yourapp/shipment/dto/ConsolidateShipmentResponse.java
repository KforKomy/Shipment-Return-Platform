package com.shipmentplatform.yourapp.shipment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Response payload for {@code POST /api/v1/shipments/consolidate} (Section 3.2).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsolidateShipmentResponse {

    private Long masterShipmentId;
    private String masterTrackingNumber;

    @JsonProperty("isConsolidated")
    private boolean isConsolidated;

    private int childCount;
    private BigDecimal aggregatedWeightKg;
    private BigDecimal discountedBundleCost;
}
