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
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "pickups")
public class Pickup {

    @Transient
    public static final String SEQUENCE_NAME = "pickups_sequence";

    @Id
    private Long pickupId;

    private Long warehouseAddressId;

    @Indexed
    private String carrierCode;

    @Indexed
    private LocalDate scheduledDate;

    private LocalTime timeWindowStart;
    private LocalTime timeWindowEnd;

    private List<Long> shipmentIds;
    private double totalBatchWeightKg;

    @Indexed
    private PickupStatus status;

    private Long requestedByUserId;
    private String lastReason;

    private Instant createdAt;
    private Instant updatedAt;
}