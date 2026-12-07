package com.shipmentplatform.yourapp.integration;

import java.util.List;

public interface ShipmentGateway {
    ShipmentInfo getShipmentById(Long shipmentId);
    List<ShipmentInfo> getShipmentsByIds(List<Long> shipmentIds);
    void markPickupScheduled(List<Long> shipmentIds);
    void releaseFromPickup(List<Long> shipmentIds);
}