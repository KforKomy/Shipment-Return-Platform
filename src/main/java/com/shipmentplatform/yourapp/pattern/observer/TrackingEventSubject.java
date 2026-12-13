package com.shipmentplatform.yourapp.pattern.observer;

import com.shipmentplatform.yourapp.shipment.model.Shipment;

public interface TrackingEventSubject {

    void registerObserver(TrackingObserver observer);

    void removeObserver(TrackingObserver observer);

    void notifyObservers(Shipment shipment, TrackingEvent trackingEvent);
}
