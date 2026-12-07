package com.shipmentplatform.yourapp.shipment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Detailed shipment response including composite tree and itemized cost breakdown
 * for {@code GET /api/v1/shipments/{shipmentId}} (Section 3.4).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentDetailResponse {

    private Long shipmentId;
    private String trackingNumber;
    private String quoteId;
    private String bundleName;
    private Long senderAddressId;
    private Long recipientAddressId;
    private Long destinationHubAddressId;
    private String carrierCode;
    private String serviceCode;
    private ShipmentStatus status;
    private Instant deliveredAt;
    private boolean containsHazmat;
    private List<String> optionalServices;
    private BigDecimal totalDeclaredValue;
    private BigDecimal totalWeightKg;

    @JsonProperty("isConsolidated")
    private boolean isConsolidated;

    private List<Long> childShipmentIds;
    private List<ParcelItem> parcels;
    private CostBreakdown costBreakdown;
    private CompositeNodeResponse compositeTree;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CostBreakdown {
        private BigDecimal baseCost;
        private BigDecimal weightAndDistanceCost;
        private BigDecimal optionalServicesCost;
        private BigDecimal totalCost;
        private String currency;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CompositeNodeResponse {
        private String name;
        private boolean composite;
        private int parcelCount;
        private BigDecimal totalWeightKg;
        private BigDecimal totalDeclaredValue;
        private boolean containsHazmat;
        private List<CompositeNodeResponse> children;
    }
}
