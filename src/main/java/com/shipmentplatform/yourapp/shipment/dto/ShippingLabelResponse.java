package com.shipmentplatform.yourapp.shipment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingLabelResponse {

    private Long shipmentId;
    private String trackingNumber;
    private String carrierFormat;
    private String barcodeData;
    private String routingCode;
    private String labelPayload;
}
