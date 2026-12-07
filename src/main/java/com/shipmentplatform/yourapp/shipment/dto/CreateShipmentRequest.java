package com.shipmentplatform.yourapp.shipment.dto;

import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Request payload for {@code POST /api/v1/shipments} (Section 3.1).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateShipmentRequest {

    private String quoteId;

    @NotNull(message = "senderAddressId is required")
    private Long senderAddressId;

    @NotNull(message = "recipientAddressId is required")
    private Long recipientAddressId;

    @NotBlank(message = "carrierCode is required")
    private String carrierCode;

    @NotBlank(message = "serviceCode is required")
    private String serviceCode;

    private List<String> optionalServices;

    @NotEmpty(message = "At least one parcel is required")
    private List<@Valid ParcelItem> parcels;

    private BigDecimal baseCost;
    private BigDecimal weightAndDistanceCost;
    private String currency;
}
