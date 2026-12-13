package com.shipmentplatform.yourapp.pattern.command;

import com.shipmentplatform.yourapp.pickup.dto.ReschedulePickupRequest;
import com.shipmentplatform.yourapp.pickup.model.Pickup;
import com.shipmentplatform.yourapp.pickup.model.enums.PickupStatus;

import java.time.LocalDate;
import java.time.LocalTime;

public class ReschedulePickupCommand implements DispatchCommand {

    private final PickupDispatchReceiver receiver;
    private Pickup pickup;
    private final ReschedulePickupRequest request;

    private final Pickup beforeSnapshot;
    private final PickupStatus previousStatus;
    private final LocalDate previousDate;
    private final LocalTime previousStart;
    private final LocalTime previousEnd;

    public ReschedulePickupCommand(PickupDispatchReceiver receiver,
                                   Pickup pickup,
                                   ReschedulePickupRequest request) {
        this.receiver = receiver;
        this.pickup = pickup;
        this.request = request;

        // Capture snapshot before mutation
        this.previousStatus = pickup.getStatus();
        this.previousDate = pickup.getScheduledDate();
        this.previousStart = pickup.getTimeWindowStart();
        this.previousEnd = pickup.getTimeWindowEnd();
        this.beforeSnapshot = Pickup.builder()
                .status(previousStatus)
                .scheduledDate(previousDate)
                .timeWindowStart(previousStart)
                .timeWindowEnd(previousEnd)
                .build();
    }

    // Constructor used when reconstructing command from persisted audit log for undo()
    public ReschedulePickupCommand(PickupDispatchReceiver receiver,
                                   Pickup pickup,
                                   PickupStatus previousStatus,
                                   LocalDate previousDate,
                                   LocalTime previousStart,
                                   LocalTime previousEnd) {
        this.receiver = receiver;
        this.pickup = pickup;
        this.request = null;
        this.previousStatus = previousStatus;
        this.previousDate = previousDate;
        this.previousStart = previousStart;
        this.previousEnd = previousEnd;
        this.beforeSnapshot = null;
    }

    @Override
    public Pickup execute() {
        this.pickup = receiver.reschedulePickup(
                pickup,
                request.getNewDate(),
                request.getNewTimeWindowStart(),
                request.getNewTimeWindowEnd(),
                request.getReason()
        );
        return this.pickup;
    }

    @Override
    public Pickup undo() {
        this.pickup = receiver.restorePickupState(
                pickup,
                previousStatus,
                previousDate,
                previousStart,
                previousEnd,
                "Undo reschedule pickup",
                false
        );
        return this.pickup;
    }

    @Override
    public String getActionName() {
        return "RESCHEDULE_PICKUP";
    }

    @Override
    public String getDetails() {
        return "Moved to " + pickup.getScheduledDate()
                + " " + pickup.getTimeWindowStart()
                + "-" + pickup.getTimeWindowEnd()
                + " (Reason: " + request.getReason() + ")";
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