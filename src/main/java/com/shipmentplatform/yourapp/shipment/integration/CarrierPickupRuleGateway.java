package com.shipmentplatform.yourapp.shipment.integration;

public interface CarrierPickupRuleGateway {
    void validatePickupConstraints(String carrierCode, AddressInfo warehouseAddress, double totalBatchWeightKg);
}