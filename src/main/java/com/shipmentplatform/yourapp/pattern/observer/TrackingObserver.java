package com.shipmentplatform.yourapp.pattern.observer;

import com.shipmentplatform.yourapp.shipment.model.Shipment;

public interface TrackingObserver {

    void onTrackingEvent(Shipment shipment, TrackingEvent trackingEvent);
}
