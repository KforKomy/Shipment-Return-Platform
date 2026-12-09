package com.shipmentplatform.yourapp.dto.response;

import com.shipmentplatform.yourapp.model.Notification;

import java.time.Instant;

public record NotificationResponse(
        String notificationId,
        String recipientUserId,
        Long shipmentId,
        String trackingNumber,
        String trackingEventId,
        String eventType,
        String subStatus,
        String title,
        String message,
        boolean read,
        Instant createdAt
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getNotificationId(),
                notification.getRecipientUserId(),
                notification.getShipmentId(),
                notification.getTrackingNumber(),
                notification.getTrackingEventId(),
                notification.getEventType(),
                notification.getSubStatus(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
