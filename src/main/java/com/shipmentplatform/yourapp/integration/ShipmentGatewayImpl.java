package com.shipmentplatform.yourapp.integration;

import com.shipmentplatform.yourapp.common.exception.ResourceNotFoundException;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import com.shipmentplatform.yourapp.shipment.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Default {@link ShipmentGateway} implementation backed by {@link ShipmentRepository}.
 */
@Service
@RequiredArgsConstructor
public class ShipmentGatewayImpl implements ShipmentGateway {

    private final ShipmentRepository shipmentRepository;

    @Override
    public Optional<ShipmentDetails> findById(Long shipmentId) {
        return shipmentRepository.findById(shipmentId).map(this::toDetails);
    }

    @Override
    public List<ShipmentDetails> findAllByIds(Collection<Long> shipmentIds) {
        if (shipmentIds == null || shipmentIds.isEmpty()) {
            return List.of();
        }
        return shipmentRepository.findByShipmentIdIn(shipmentIds).stream()
                .map(this::toDetails)
                .toList();
    }

    @Override
    public Optional<ShipmentDetails> findByTrackingNumber(String trackingNumber) {
        return shipmentRepository.findByTrackingNumber(trackingNumber).map(this::toDetails);
    }

    @Override
    public void markPickupScheduled(Collection<Long> shipmentIds) {
        if (shipmentIds == null || shipmentIds.isEmpty()) {
            return;
        }
        List<Shipment> shipments = shipmentRepository.findByShipmentIdIn(shipmentIds);
        Set<Long> foundIds = shipments.stream()
                .map(Shipment::getShipmentId)
                .collect(Collectors.toSet());

        List<Long> missingIds = shipmentIds.stream()
                .filter(id -> !foundIds.contains(id))
                .toList();
        if (!missingIds.isEmpty()) {
            throw new ResourceNotFoundException("Shipment(s) not found: " + missingIds);
        }

        Instant now = Instant.now();
        for (Shipment shipment : shipments) {
            shipment.setStatus(ShipmentStatus.PICKUP_SCHEDULED);
            shipment.setUpdatedAt(now);
        }
        shipmentRepository.saveAll(shipments);
    }

    @Override
    public void releasePickupScheduled(Collection<Long> shipmentIds) {
        if (shipmentIds == null || shipmentIds.isEmpty()) {
            return;
        }
        List<Shipment> shipments = shipmentRepository.findByShipmentIdIn(shipmentIds);
        Instant now = Instant.now();
        boolean modified = false;
        for (Shipment shipment : shipments) {
            if (shipment.getStatus() == ShipmentStatus.PICKUP_SCHEDULED) {
                shipment.setStatus(ShipmentStatus.LABEL_CREATED);
                shipment.setUpdatedAt(now);
                modified = true;
            }
        }
        if (modified) {
            shipmentRepository.saveAll(shipments);
        }
    }

    private ShipmentDetails toDetails(Shipment shipment) {
        return new ShipmentDetails(
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getCarrierCode(),
                shipment.getServiceCode(),
                shipment.getStatus(),
                shipment.getDeliveredAt(),
                shipment.isContainsHazmat(),
                shipment.getOptionalServices() != null ? List.copyOf(shipment.getOptionalServices()) : List.of(),
                shipment.getTotalDeclaredValue(),
                shipment.getTotalWeightKg()
        );
    }
}
