package com.shipmentplatform.yourapp.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulePickupRequest {

    @NotNull(message = "warehouseAddressId is required")
    private Long warehouseAddressId;

    @NotBlank(message = "carrierCode is required")
    private String carrierCode;

    @NotNull(message = "scheduledDate is required")
    private LocalDate scheduledDate;

    @NotNull(message = "timeWindowStart is required")
    private LocalTime timeWindowStart;

    @NotNull(message = "timeWindowEnd is required")
    private LocalTime timeWindowEnd;

    @NotEmpty(message = "At least one shipmentId must be provided")
    private List<@NotNull(message = "shipmentId cannot be null") Long> shipmentIds;
}