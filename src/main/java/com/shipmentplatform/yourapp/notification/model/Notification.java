package com.shipmentplatform.yourapp.notification.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notifications")
@CompoundIndex(name = "recipient_read_created_idx", def = "{'recipientUserId': 1, 'read': 1, 'createdAt': -1}")
public class Notification {

    @Id
    private String notificationId;

    @Indexed
    private String recipientUserId;

    @Indexed
    private Long shipmentId;

    @Indexed
    private String trackingNumber;

    private String trackingEventId;

    private String eventType;

    private String subStatus;

    private String title;

    private String message;

    @Builder.Default
    private boolean read = false;

    @CreatedDate
    private Instant createdAt;
}
