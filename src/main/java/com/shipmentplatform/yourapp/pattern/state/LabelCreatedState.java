package com.shipmentplatform.yourapp.pattern.state;

import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class LabelCreatedState implements ShipmentState {

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.LABEL_CREATED;
    }

    @Override
    public Set<ShipmentStatus> allowedTransitions() {
        return EnumSet.of(
                ShipmentStatus.PICKUP_SCHEDULED,
                ShipmentStatus.IN_TRANSIT,
                ShipmentStatus.EXCEPTION
        );
    }
}
