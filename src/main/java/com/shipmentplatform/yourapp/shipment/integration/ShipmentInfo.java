package com.shipmentplatform.yourapp.shipment.integration;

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

    public static ShipmentInfo from(ShipmentGateway.ShipmentDetails details) {
        return ShipmentInfo.builder()
                .shipmentId(details.shipmentId())
                .trackingNumber(details.trackingNumber())
                .merchantId(details.merchantId())
                .carrierCode(details.carrierCode())
                .status(details.status() != null ? details.status().name() : null)
                .totalWeightKg(details.totalWeightKg() != null ? details.totalWeightKg().doubleValue() : 0.0)
                .deliveredAt(details.deliveredAt())
                .optionalServices(details.optionalServices())
                .containsHazmat(details.containsHazmat())
                .totalDeclaredValue(details.totalDeclaredValue())
                .build();
    }
}