package com.shipmentplatform.yourapp.pattern.observer;

import com.shipmentplatform.yourapp.shipment.model.Shipment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Component
public class TrackingEventPublisher implements TrackingEventSubject {

    private final List<TrackingObserver> observers = new CopyOnWriteArrayList<>();

    public TrackingEventPublisher() {
        this(List.of());
    }

    @Autowired
    public TrackingEventPublisher(List<TrackingObserver> initialObservers) {
        if (initialObservers != null) {
            for (TrackingObserver observer : initialObservers) {
                if (observer != null) {
                    registerObserver(observer);
                }
            }
        }
    }

    @Override
    public void registerObserver(TrackingObserver observer) {
        if (observer == null) {
            throw new IllegalArgumentException("Observer must not be null");
        }
        if (!observers.contains(observer)) {
            observers.add(observer);
            log.debug("Registered tracking observer: {}", observer.getClass().getSimpleName());
        }
    }

    @Override
    public void removeObserver(TrackingObserver observer) {
        if (observer != null && observers.remove(observer)) {
            log.debug("Removed tracking observer: {}", observer.getClass().getSimpleName());
        }
    }

    List<TrackingObserver> getRegisteredObservers() {
        return List.copyOf(observers);
    }

    @Override
    public void notifyObservers(Shipment shipment, TrackingEvent trackingEvent) {
        if (shipment == null || trackingEvent == null) {
            throw new IllegalArgumentException("Shipment and TrackingEvent must not be null");
        }

        String trackingNumber = shipment.getTrackingNumber() != null
                ? shipment.getTrackingNumber()
                : trackingEvent.getTrackingNumber();

        log.info("Publishing tracking event [type={}, trackingNumber={}] to {} observer(s)",
                trackingEvent.getEventType(), trackingNumber, observers.size());

        for (TrackingObserver observer : observers) {
            try {
                observer.onTrackingEvent(shipment, trackingEvent);
            } catch (Exception ex) {
                log.error("Observer {} failed while handling tracking event [type={}, trackingNumber={}]: {}",
                        observer.getClass().getSimpleName(),
                        trackingEvent.getEventType(),
                        trackingNumber,
                        ex.getMessage(),
                        ex);
            }
        }
    }
}
