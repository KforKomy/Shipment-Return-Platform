package com.shipmentplatform.yourapp.pattern.state;

import com.shipmentplatform.yourapp.common.web.ConflictException;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.util.Set;

/**
 * GoF State Pattern (State): Encapsulates valid lifecycle transitions for each ShipmentStatus.
 */
public interface ShipmentState {

    ShipmentStatus getStatus();

    Set<ShipmentStatus> allowedTransitions();

    default ShipmentStatus transitionTo(ShipmentStatus target) {
        if (target == null || !allowedTransitions().contains(target)) {
            throw new ConflictException(
                    "Illegal state transition from " + getStatus() + " to " + target
            );
        }
        return target;
    }
}
