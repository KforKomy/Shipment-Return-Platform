package com.shipmentplatform.yourapp.shipment.model;

public enum ShipmentStatus {
    CREATED,
    LABEL_CREATED,
    PICKUP_SCHEDULED,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    EXCEPTION,
    RETURNED
}
