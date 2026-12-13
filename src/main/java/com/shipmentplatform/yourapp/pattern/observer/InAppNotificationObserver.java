package com.shipmentplatform.yourapp.pattern.observer;

import com.shipmentplatform.yourapp.notification.model.Notification;
import com.shipmentplatform.yourapp.pattern.observer.NotificationRecipientResolver.Recipient;
import com.shipmentplatform.yourapp.notification.repository.NotificationRepository;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class InAppNotificationObserver implements TrackingObserver {

    private final NotificationRepository notificationRepository;
    private final NotificationRecipientResolver recipientResolver;

    @Override
    public void onTrackingEvent(Shipment shipment, TrackingEvent trackingEvent) {
        if (shipment == null || trackingEvent == null) {
            log.warn("Ignoring in-app notification because shipment or trackingEvent is null");
            return;
        }

        String trackingNumber = trackingEvent.resolveTrackingNumber(shipment);
        List<Recipient> recipients = recipientResolver.resolveRecipients(shipment, trackingEvent)
                .stream()
                .filter(Recipient::hasUserId)
                .toList();

        if (recipients.isEmpty()) {
            log.warn("No recipient user IDs resolved for shipmentId={}, trackingNumber={}; skipping in-app notification",
                    shipment.getShipmentId(), trackingNumber);
            return;
        }

        String eventType = trackingEvent.resolveEventType(shipment);
        String title = buildTitle(eventType, trackingNumber, trackingEvent.getSubStatus());
        String message = buildMessage(shipment, trackingEvent, eventType, trackingNumber);
        Instant now = Instant.now();

        List<Notification> notifications = recipients.stream()
                .map(recipient -> Notification.builder()
                        .recipientUserId(recipient.userId())
                        .shipmentId(shipment.getShipmentId())
                        .trackingNumber(trackingNumber)
                        .trackingEventId(trackingEvent.getTrackingEventId())
                        .eventType(eventType)
                        .subStatus(trackingEvent.getSubStatus())
                        .title(title)
                        .message(message)
                        .read(false)
                        .createdAt(now)
                        .build())
                .toList();

        notificationRepository.saveAll(notifications);
        log.info("Persisted {} in-app notification(s) for trackingNumber={} [eventType={}]",
                notifications.size(), trackingNumber, eventType);
    }

    private String buildTitle(String eventType, String trackingNumber, String subStatus) {
        if ("EXCEPTION".equals(eventType)) {
            if (subStatus != null && !subStatus.isBlank()) {
                return "Delivery Exception: " + trackingNumber + " (" + subStatus.trim() + ")";
            }
            return "Delivery Exception: " + trackingNumber;
        }
        if ("DELIVERED".equals(eventType)) {
            return "Shipment Delivered: " + trackingNumber;
        }
        return "Shipment Update (" + eventType + "): " + trackingNumber;
    }

    private String buildMessage(
            Shipment shipment,
            TrackingEvent event,
            String eventType,
            String trackingNumber
    ) {
        StringBuilder sb = new StringBuilder();
        if ("EXCEPTION".equals(eventType)) {
            sb.append("Alert: Shipment ").append(trackingNumber).append(" encountered a delivery exception");
        } else {
            sb.append("Shipment ").append(trackingNumber).append(" status updated to ").append(eventType);
        }

        if (event.getSubStatus() != null && !event.getSubStatus().isBlank()) {
            sb.append(" [").append(event.getSubStatus().trim()).append("]");
        }
        if (shipment.getCarrierCode() != null && !shipment.getCarrierCode().isBlank()) {
            sb.append(" via ").append(shipment.getCarrierCode().trim());
        }
        if (event.getLocation() != null && !event.getLocation().isBlank()) {
            sb.append(" at ").append(event.getLocation().trim());
        }
        if (event.getDescription() != null && !event.getDescription().isBlank()) {
            sb.append(". Details: ").append(event.getDescription().trim());
        } else {
            sb.append('.');
        }

        return sb.toString();
    }
}
