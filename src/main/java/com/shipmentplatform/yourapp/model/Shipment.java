package com.shipmentplatform.yourapp.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "shipments")
public class Shipment {

    @Id
    private String shipmentId;

    @Indexed
    private String userId;

    @Indexed(unique = true, sparse = true)
    private String trackingNumber;

    private Address senderAddress;

    private Address recipientAddress;

    private String carrierCode;

    private String serviceTier;

    @Builder.Default
    private List<Parcel> parcels = new ArrayList<>();

    private BigDecimal totalWeightKg;

    private BigDecimal totalCost;

    @Builder.Default
    private String currency = "USD";

    @Builder.Default
    private ShipmentStatus status = ShipmentStatus.CREATED;

    private boolean consolidated;

    private boolean deliveredOnTime;

    private boolean hasClaim;

    private boolean returned;

    private Instant estimatedDeliveryAt;

    private Instant deliveredAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
