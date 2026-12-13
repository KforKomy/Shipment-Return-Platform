package com.shipmentplatform.yourapp.pattern.state;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class InTransitState implements ShipmentState {

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.IN_TRANSIT;
    }

    @Override
    public Set<ShipmentStatus> allowedTransitions() {
        return EnumSet.of(
                ShipmentStatus.IN_TRANSIT,
                ShipmentStatus.OUT_FOR_DELIVERY,
                ShipmentStatus.DELIVERED,
                ShipmentStatus.EXCEPTION
        );
    }
}
