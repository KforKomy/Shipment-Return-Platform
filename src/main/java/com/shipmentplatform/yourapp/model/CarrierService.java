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

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "carrier_services")
public class CarrierService {

    @Id
    private String id;

    @Indexed(unique = true)
    private String carrierCode;

    private String carrierName;

    private String serviceTier;

    private BigDecimal baseRate;

    private BigDecimal perKgRate;

    private BigDecimal maxWeightKg;

    private int estimatedDeliveryDays;

    @Builder.Default
    private boolean active = true;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
