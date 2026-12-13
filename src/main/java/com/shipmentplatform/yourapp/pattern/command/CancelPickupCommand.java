package com.shipmentplatform.yourapp.pattern.command;

import com.shipmentplatform.yourapp.pickup.dto.CancelPickupRequest;
import com.shipmentplatform.yourapp.pickup.model.Pickup;
import com.shipmentplatform.yourapp.pickup.model.enums.PickupStatus;

public class CancelPickupCommand implements DispatchCommand {

    private final PickupDispatchReceiver receiver;
    private Pickup pickup;
    private final CancelPickupRequest request;

    private final Pickup beforeSnapshot;
    private final PickupStatus previousStatus;

    public CancelPickupCommand(PickupDispatchReceiver receiver,
                               Pickup pickup,
                               CancelPickupRequest request) {
        this.receiver = receiver;
        this.pickup = pickup;
        this.request = request;

        // Capture snapshot before mutation
        this.previousStatus = pickup.getStatus();
        this.beforeSnapshot = Pickup.builder()
                .status(previousStatus)
                .scheduledDate(pickup.getScheduledDate())
                .timeWindowStart(pickup.getTimeWindowStart())
                .timeWindowEnd(pickup.getTimeWindowEnd())
                .build();
    }

    // Constructor used when reconstructing command from persisted audit log for undo()
    public CancelPickupCommand(PickupDispatchReceiver receiver,
                               Pickup pickup,
                               PickupStatus previousStatus) {
        this.receiver = receiver;
        this.pickup = pickup;
        this.request = null;
        this.previousStatus = previousStatus;
        this.beforeSnapshot = null;
    }

    @Override
    public Pickup execute() {
        this.pickup = receiver.cancelPickup(pickup, request.getReason());
        return this.pickup;
    }

    @Override
    public Pickup undo() {
        this.pickup = receiver.restorePickupState(
                pickup,
                previousStatus,
                null,
                null,
                null,
                "Undo cancel pickup",
                true
        );
        return this.pickup;
    }

    @Override
    public String getActionName() {
        return "CANCEL_PICKUP";
    }

    @Override
    public String getDetails() {
        return "Pickup cancelled (Reason: " + request.getReason() + ")";
    }

    @Override
    public Pickup getBeforeSnapshot() {
        return beforeSnapshot;
    }

    @Override
    public Pickup getTargetPickup() {
        return pickup;
    }
}