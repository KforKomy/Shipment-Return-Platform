package com.shipmentplatform.yourapp.integration;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Integration port exposing Shipment details and pickup lifecycle hooks
 * to Pickup, Returns, and Claims modules.
 */
public interface ShipmentGateway {

    Optional<ShipmentDetails> findById(Long shipmentId);

    List<ShipmentDetails> findAllByIds(Collection<Long> shipmentIds);

    Optional<ShipmentDetails> findByTrackingNumber(String trackingNumber);

    void markPickupScheduled(Collection<Long> shipmentIds);

    void releasePickupScheduled(Collection<Long> shipmentIds);

    record ShipmentDetails(
            Long shipmentId,
            String trackingNumber,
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
