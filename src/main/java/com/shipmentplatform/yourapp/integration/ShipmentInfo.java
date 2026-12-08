package com.shipmentplatform.yourapp.integration;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentInfo {
    private Long shipmentId;
    private String trackingNumber;
    private Long merchantId;
    private Long customerId;
    private String carrierCode;
    private String status;             
    private double totalWeightKg;
    private Instant deliveredAt;
    private List<String> optionalServices; 
    private boolean containsHazmat;
    private BigDecimal totalDeclaredValue;
    private List<Long> itemIds;
}