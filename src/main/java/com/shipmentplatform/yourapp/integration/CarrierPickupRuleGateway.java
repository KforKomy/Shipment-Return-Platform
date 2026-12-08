package com.shipmentplatform.yourapp.integration;

public interface CarrierPickupRuleGateway {
    void validatePickupConstraints(String carrierCode, AddressInfo warehouseAddress, double totalBatchWeightKg);
}