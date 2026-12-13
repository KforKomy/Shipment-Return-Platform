package com.shipmentplatform.yourapp.tracking.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "tracking_events")
public class TrackingEventRecord {

    @Id
    private String id;

    private Long shipmentId;

    @Indexed
    private String trackingNumber;

    private String eventType;

    private String subStatus;

    private String location;

    private String description;

    private Instant eventTimestamp;

    @CreatedDate
    private Instant createdAt;
}
