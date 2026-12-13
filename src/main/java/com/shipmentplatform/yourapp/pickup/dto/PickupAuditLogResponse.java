package com.shipmentplatform.yourapp.pickup.dto;

import com.shipmentplatform.yourapp.pickup.model.PickupAuditLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PickupAuditLogResponse {

    private Long commandId;
    private String action;
    private String executedBy;
    private Instant executedAt;
    private String details;
    private boolean undone;

    public static PickupAuditLogResponse from(PickupAuditLog log) {
        return PickupAuditLogResponse.builder()
                .commandId(log.getCommandId())
                .action(log.getAction())
                .executedBy(log.getExecutedBy())
                .executedAt(log.getExecutedAt())
                .details(log.getDetails())
                .undone(log.isUndone())
                .build();
    }
}