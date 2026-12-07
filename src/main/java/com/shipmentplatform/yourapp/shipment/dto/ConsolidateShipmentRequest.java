package com.shipmentplatform.yourapp.shipment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request payload for {@code POST /api/v1/shipments/consolidate} (Section 3.2).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsolidateShipmentRequest {

    @NotBlank(message = "bundleName is required")
    private String bundleName;

    @NotNull(message = "senderAddressId is required")
    private Long senderAddressId;

    @NotNull(message = "destinationHubAddressId is required")
    private Long destinationHubAddressId;

    @NotBlank(message = "carrierCode is required")
    private String carrierCode;

    @NotBlank(message = "serviceCode is required")
    private String serviceCode;

    @NotEmpty(message = "childShipmentIds must not be empty")
    private List<Long> childShipmentIds;

    private List<String> optionalServices;
}
