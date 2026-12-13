package com.shipmentplatform.yourapp.pattern.state;

import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/**
 * GoF State Pattern (Context): Resolves the current ShipmentState and enforces
 * valid lifecycle transitions before mutating Shipment.status.
 */
@Component
public class ShipmentStateContext {

    private final Map<ShipmentStatus, ShipmentState> states;

    public ShipmentStateContext() {
        Map<ShipmentStatus, ShipmentState> map = new EnumMap<>(ShipmentStatus.class);
        register(map, new CreatedState());
        register(map, new LabelCreatedState());
        register(map, new PickupScheduledState());
        register(map, new InTransitState());
        register(map, new OutForDeliveryState());
        register(map, new ExceptionState());
        register(map, new DeliveredState());
        register(map, new ReturnedState());
        this.states = Map.copyOf(map);
    }

    public ShipmentStatus transition(Shipment shipment, ShipmentStatus targetStatus, Instant eventTimestamp) {
        ShipmentStatus currentStatus = shipment.getStatus() != null
                ? shipment.getStatus()
                : ShipmentStatus.CREATED;

        ShipmentState currentState = states.get(currentStatus);
        if (currentState == null) {
            throw new IllegalStateException("Unsupported shipment status: " + currentStatus);
        }

        ShipmentStatus nextStatus = currentState.transitionTo(targetStatus);
        shipment.setStatus(nextStatus);
        if (nextStatus == ShipmentStatus.DELIVERED && shipment.getDeliveredAt() == null) {
            shipment.setDeliveredAt(eventTimestamp != null ? eventTimestamp : Instant.now());
        }
        return nextStatus;
    }

    private void register(Map<ShipmentStatus, ShipmentState> map, ShipmentState state) {
        map.put(state.getStatus(), state);
    }
}
