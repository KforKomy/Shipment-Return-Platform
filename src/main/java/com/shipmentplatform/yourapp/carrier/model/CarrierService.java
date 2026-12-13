package com.shipmentplatform.yourapp.carrier.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One document per (carrierCode, serviceCode).
 * CHANGED vs. the original: carrierCode is no longer unique by itself (a carrier has several
 * services); uniqueness is now the pair. Added serviceCode and perKmRate.
 * serviceTier is kept and is used as the display name (e.g. "Next Day Air").
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "carrier_services")
@CompoundIndex(name = "carrier_service_unique", def = "{'carrierCode': 1, 'serviceCode': 1}", unique = true)
public class CarrierService {

    @Id
    private String id;

    @Indexed
    private String carrierCode;

    private String carrierName;

    private String serviceCode;

    private String serviceTier;

    private BigDecimal baseRate;

    private BigDecimal perKgRate;

    @Builder.Default
    private BigDecimal perKmRate = BigDecimal.ZERO;

    private BigDecimal maxWeightKg;

    private int estimatedDeliveryDays;

    @Builder.Default
    private boolean active = true;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
