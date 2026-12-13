package com.shipmentplatform.yourapp.pattern.state;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class ReturnedState implements ShipmentState {

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.RETURNED;
    }

    @Override
    public Set<ShipmentStatus> allowedTransitions() {
        return EnumSet.noneOf(ShipmentStatus.class);
    }
}
