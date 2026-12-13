package com.shipmentplatform.yourapp.shipment.integration;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

// Cross-module port exposing shipment state and pickup scheduling hooks
public interface ShipmentGateway {

    Optional<ShipmentDetails> findById(Long shipmentId);

    List<ShipmentDetails> findAllByIds(Collection<Long> shipmentIds);

    Optional<ShipmentDetails> findByTrackingNumber(String trackingNumber);

    void markPickupScheduled(Collection<Long> shipmentIds);

    void releasePickupScheduled(Collection<Long> shipmentIds);

    record ShipmentDetails(
            Long shipmentId,
            String trackingNumber,
            Long merchantId,
            String carrierCode,
            String serviceCode,
            ShipmentStatus status,
            Instant deliveredAt,
            boolean containsHazmat,
            List<String> optionalServices,
            BigDecimal totalDeclaredValue,
            BigDecimal totalWeightKg
    ) {
    }
}
