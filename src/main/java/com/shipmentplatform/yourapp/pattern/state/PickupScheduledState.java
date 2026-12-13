package com.shipmentplatform.yourapp.pattern.state;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class PickupScheduledState implements ShipmentState {

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.PICKUP_SCHEDULED;
    }

    @Override
    public Set<ShipmentStatus> allowedTransitions() {
        return EnumSet.of(
                ShipmentStatus.IN_TRANSIT,
                ShipmentStatus.OUT_FOR_DELIVERY,
                ShipmentStatus.EXCEPTION
        );
    }
}
