package com.shipmentplatform.yourapp.integration;

import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Component
public class StubIntegrationGateways implements AddressGateway, ShipmentGateway, CarrierPickupRuleGateway {

    private static final Set<String> SUPPORTED_COUNTRIES = Set.of("EG", "AE", "SA");

    @Override
    public AddressInfo getAddressById(Long addressId) {
        return AddressInfo.builder()
                .addressId(addressId)
                .ownerUserId(101L)
                .city("Cairo")
                .country("EG")
                .postalCode("11511")
                .addressType("SENDER")
                .build();
    }

    @Override
    public ShipmentInfo getShipmentById(Long shipmentId) {
        return ShipmentInfo.builder()
                .shipmentId(shipmentId)
                .trackingNumber("TRK-DHL-" + shipmentId)
                .merchantId(101L)
                .customerId(202L)
                .carrierCode("DHL_SIM")
                .status("DELIVERED")
                .totalWeightKg(6.2)
                .deliveredAt(Instant.now().minus(3, ChronoUnit.DAYS))
                .optionalServices(List.of("INSURANCE"))
                .containsHazmat(false)
                .totalDeclaredValue(new BigDecimal("120.00"))
                .itemIds(List.of(1L, 2L))
                .build();
    }

    @Override
    public List<ShipmentInfo> getShipmentsByIds(List<Long> shipmentIds) {
        return shipmentIds.stream()
                .map(id -> ShipmentInfo.builder()
                        .shipmentId(id)
                        .trackingNumber("TRK-DHL-" + id)
                        .merchantId(101L)
                        .customerId(202L)
                        .carrierCode("DHL_SIM")
                        .status("LABEL_CREATED")
                        .totalWeightKg(6.2)
                        .optionalServices(List.of("INSURANCE"))
                        .containsHazmat(false)
                        .totalDeclaredValue(new BigDecimal("120.00"))
                        .itemIds(List.of(1L))
                        .build())
                .toList();
    }

    @Override
    public void markPickupScheduled(List<Long> shipmentIds) {
        // Hook for Anas's ShipmentState transition -> PICKUP_SCHEDULED
    }

    @Override
    public void releaseFromPickup(List<Long> shipmentIds) {
        // Hook for releasing shipments back to LABEL_CREATED when pickup is cancelled
    }

    @Override
    public void validatePickupConstraints(String carrierCode, AddressInfo warehouseAddress, double totalBatchWeightKg) {
        if (warehouseAddress.getCountry() == null || !SUPPORTED_COUNTRIES.contains(warehouseAddress.getCountry().toUpperCase())) {
            throw new BadRequestException("Address country '" + warehouseAddress.getCountry() + "' is outside carrier pickup zone for " + carrierCode);
        }
        double maxVehicleCapacityKg = "ARAMEX_SIM".equalsIgnoreCase(carrierCode) ? 250.0 : 500.0;
        if (totalBatchWeightKg > maxVehicleCapacityKg) {
            throw new BadRequestException("Total batch weight (" + totalBatchWeightKg + " kg) exceeds " + carrierCode + " vehicle capacity (" + maxVehicleCapacityKg + " kg)");
        }
    }
}