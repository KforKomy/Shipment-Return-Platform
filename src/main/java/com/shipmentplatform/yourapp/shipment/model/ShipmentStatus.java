package com.shipmentplatform.yourapp.shipment.model;

/**
 * Lifecycle states of a shipment as defined in api_specification.md.
 */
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
