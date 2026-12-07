package com.shipmentplatform.yourapp.shipment.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * MongoDB document representing either a single shipment or a consolidated master bundle.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "shipments")
public class Shipment {

    public static final String SEQUENCE_NAME = "shipments_sequence";

    @Id
    private Long shipmentId;

    @Indexed(unique = true)
    private String trackingNumber;

    private String quoteId;
    private String bundleName;

    private Long merchantId;
    private String createdBy;

    private Long senderAddressId;
    private Long recipientAddressId;
    private Long destinationHubAddressId;

    private String carrierCode;
    private String serviceCode;

    private ShipmentStatus status;
    private Instant deliveredAt;

    private boolean containsHazmat;

    @Builder.Default
    private List<String> optionalServices = new ArrayList<>();

    private BigDecimal totalDeclaredValue;
    private BigDecimal totalWeightKg;

    private BigDecimal baseCost;
    private BigDecimal weightAndDistanceCost;
    private BigDecimal optionalServicesCost;
    private BigDecimal totalCost;
    private String currency;

    @JsonProperty("isConsolidated")
    private boolean isConsolidated;

    @Builder.Default
    private List<Long> childShipmentIds = new ArrayList<>();

    @Builder.Default
    private List<ParcelItem> parcels = new ArrayList<>();

    private Instant createdAt;
    private Instant updatedAt;
}
