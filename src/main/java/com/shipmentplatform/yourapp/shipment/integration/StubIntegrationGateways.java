package com.shipmentplatform.yourapp.shipment.integration;

import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class StubIntegrationGateways implements AddressGateway, CarrierPickupRuleGateway {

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