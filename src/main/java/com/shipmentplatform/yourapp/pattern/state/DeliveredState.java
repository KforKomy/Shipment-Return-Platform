package com.shipmentplatform.yourapp.pattern.state;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class DeliveredState implements ShipmentState {

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.DELIVERED;
    }

    @Override
    public Set<ShipmentStatus> allowedTransitions() {
        return EnumSet.of(ShipmentStatus.RETURNED);
    }
}
