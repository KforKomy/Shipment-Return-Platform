package com.shipmentplatform.yourapp.pattern.command;

import com.shipmentplatform.yourapp.pickup.dto.SchedulePickupRequest;
import com.shipmentplatform.yourapp.pickup.model.Pickup;

public class SchedulePickupCommand implements DispatchCommand {

    private final PickupDispatchReceiver receiver;
    private final SchedulePickupRequest request;
    private final Long requestedByUserId;
    private Pickup executedPickup;

    public SchedulePickupCommand(PickupDispatchReceiver receiver,
                                 SchedulePickupRequest request,
                                 Long requestedByUserId) {
        this.receiver = receiver;
        this.request = request;
        this.requestedByUserId = requestedByUserId;
    }

    // Constructor used when reconstructing command from persisted audit log for undo()
    public SchedulePickupCommand(PickupDispatchReceiver receiver, Pickup existingPickup) {
        this.receiver = receiver;
        this.request = null;
        this.requestedByUserId = existingPickup.getRequestedByUserId();
        this.executedPickup = existingPickup;
    }

    @Override
    public Pickup execute() {
        this.executedPickup = receiver.schedulePickup(
                request.getWarehouseAddressId(),
                request.getCarrierCode(),
                request.getScheduledDate(),
                request.getTimeWindowStart(),
                request.getTimeWindowEnd(),
                request.getShipmentIds(),
                requestedByUserId
        );
        return this.executedPickup;
    }

    @Override
    public Pickup undo() {
        return receiver.cancelPickup(executedPickup, "Undo schedule pickup");
    }

    @Override
    public String getActionName() {
        return "SCHEDULE_PICKUP";
    }

    @Override
    public String getDetails() {
        return "Scheduled for " + executedPickup.getScheduledDate()
                + " " + executedPickup.getTimeWindowStart()
                + "-" + executedPickup.getTimeWindowEnd();
    }

    @Override
    public Pickup getBeforeSnapshot() {
        return null; // No prior state before initial creation
    }

    @Override
    public Pickup getTargetPickup() {
        return executedPickup;
    }
}