package com.shipmentplatform.yourapp.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReschedulePickupRequest {

    @NotNull(message = "newDate is required")
    private LocalDate newDate;

    @NotNull(message = "newTimeWindowStart is required")
    private LocalTime newTimeWindowStart;

    @NotNull(message = "newTimeWindowEnd is required")
    private LocalTime newTimeWindowEnd;

    @NotBlank(message = "reason is required")
    private String reason;
}