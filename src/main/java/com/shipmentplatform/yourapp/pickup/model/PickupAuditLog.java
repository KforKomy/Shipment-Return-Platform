package com.shipmentplatform.yourapp.pickup.model;

import com.shipmentplatform.yourapp.pickup.model.enums.PickupStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "pickup_audit_logs")
public class PickupAuditLog {

    @Transient
    public static final String SEQUENCE_NAME = "pickup_audit_logs_sequence";

    @Id
    private Long commandId;

    @Indexed
    private Long pickupId;

    private String action;      // SCHEDULE_PICKUP, RESCHEDULE_PICKUP, CANCEL_PICKUP, UNDO_...
    private String executedBy;  // e.g. dispatcher@platform.com
    private Instant executedAt;
    private String details;

    // Persistent snapshot fields so Command.undo() works reliably across stateless HTTP requests
    private boolean undone;
    private PickupStatus previousStatus;
    private LocalDate previousScheduledDate;
    private LocalTime previousTimeWindowStart;
    private LocalTime previousTimeWindowEnd;
}