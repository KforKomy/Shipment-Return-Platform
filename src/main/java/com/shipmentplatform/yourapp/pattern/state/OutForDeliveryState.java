package com.shipmentplatform.yourapp.pattern.state;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class OutForDeliveryState implements ShipmentState {

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.OUT_FOR_DELIVERY;
    }

    @Override
    public Set<ShipmentStatus> allowedTransitions() {
        return EnumSet.of(
                ShipmentStatus.DELIVERED,
                ShipmentStatus.EXCEPTION
        );
    }
}
