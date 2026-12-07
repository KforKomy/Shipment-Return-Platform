package com.shipmentplatform.yourapp.pattern.command;

import com.shipmentplatform.yourapp.model.Pickup;

public interface DispatchCommand {

    Pickup execute();

    Pickup undo();

    String getActionName();

    String getDetails();

    Pickup getBeforeSnapshot();

    Pickup getTargetPickup();
}