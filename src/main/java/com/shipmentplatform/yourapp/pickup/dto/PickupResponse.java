package com.shipmentplatform.yourapp.pickup.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.shipmentplatform.yourapp.pickup.model.Pickup;
import com.shipmentplatform.yourapp.pickup.model.enums.PickupStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PickupResponse {

    private Long pickupId;
    private Long warehouseAddressId;
    private String carrierCode;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate scheduledDate;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime timeWindowStart;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime timeWindowEnd;

    private List<Long> shipmentIds;
    private double totalBatchWeightKg;
    private PickupStatus status;
    private String lastReason;
    private Instant createdAt;
    private Instant updatedAt;

    public static PickupResponse from(Pickup pickup) {
        return PickupResponse.builder()
                .pickupId(pickup.getPickupId())
                .warehouseAddressId(pickup.getWarehouseAddressId())
                .carrierCode(pickup.getCarrierCode())
                .scheduledDate(pickup.getScheduledDate())
                .timeWindowStart(pickup.getTimeWindowStart())
                .timeWindowEnd(pickup.getTimeWindowEnd())
                .shipmentIds(pickup.getShipmentIds())
                .totalBatchWeightKg(pickup.getTotalBatchWeightKg())
                .status(pickup.getStatus())
                .lastReason(pickup.getLastReason())
                .createdAt(pickup.getCreatedAt())
                .updatedAt(pickup.getUpdatedAt())
                .build();
    }
}