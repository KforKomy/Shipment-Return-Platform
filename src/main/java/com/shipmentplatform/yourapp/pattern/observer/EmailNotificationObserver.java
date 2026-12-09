package com.shipmentplatform.yourapp.pattern.observer;

import com.shipmentplatform.yourapp.pattern.observer.NotificationRecipientResolver.Recipient;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotificationObserver implements TrackingObserver {

    private final NotificationRecipientResolver recipientResolver;

    @Override
    public void onTrackingEvent(Shipment shipment, TrackingEvent trackingEvent) {
        if (shipment == null || trackingEvent == null) {
            log.warn("Ignoring simulated email notification because shipment or trackingEvent is null");
            return;
        }

        String trackingNumber = trackingEvent.resolveTrackingNumber(shipment);
        String eventType = trackingEvent.resolveEventType(shipment);
        List<Recipient> recipients = recipientResolver.resolveRecipients(shipment, trackingEvent);

        if (recipients.isEmpty()) {
            log.warn("Cannot simulate email notification for trackingNumber={} [eventType={}]: no recipients found",
                    trackingNumber, eventType);
            return;
        }

        String subject = buildSubject(eventType, trackingNumber);
        String message = buildMessage(shipment, trackingEvent, eventType, trackingNumber);

        for (Recipient recipient : recipients) {
            if (!recipient.hasEmail()) {
                log.warn("Skipping simulated email for recipientUserId={} on trackingNumber={}: recipient email is missing",
                        recipient.userId(), trackingNumber);
                continue;
            }
            log.info("Simulated email dispatch -> to='{}', subject='{}', message='{}'",
                    recipient.email(), subject, message);
        }
    }

    private String buildSubject(String eventType, String trackingNumber) {
        if ("EXCEPTION".equals(eventType)) {
            return "[Action Required] Delivery Exception for Shipment " + trackingNumber;
        }
        return "Tracking Update (" + eventType + ") — Shipment " + trackingNumber;
    }

    private String buildMessage(
            Shipment shipment,
            TrackingEvent event,
            String eventType,
            String trackingNumber
    ) {
        Instant timestamp = event.getEventTimestamp() != null ? event.getEventTimestamp() : Instant.now();
        StringBuilder sb = new StringBuilder();
        sb.append("Shipment ").append(trackingNumber).append(" is now ").append(eventType);

        if (event.getSubStatus() != null && !event.getSubStatus().isBlank()) {
            sb.append(" (").append(event.getSubStatus().trim()).append(')');
        }
        if (shipment.getCarrierCode() != null && !shipment.getCarrierCode().isBlank()) {
            sb.append(" | Carrier: ").append(shipment.getCarrierCode().trim());
        }
        if (event.getLocation() != null && !event.getLocation().isBlank()) {
            sb.append(" | Location: ").append(event.getLocation().trim());
        }
        if (event.getDescription() != null && !event.getDescription().isBlank()) {
            sb.append(" | Details: ").append(event.getDescription().trim());
        }
        sb.append(" | Time: ").append(timestamp);
        return sb.toString();
    }
}
