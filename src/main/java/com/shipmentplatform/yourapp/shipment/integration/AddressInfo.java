package com.shipmentplatform.yourapp.shipment.integration;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddressInfo {
    private Long addressId;
    private Long ownerUserId;
    private String city;
    private String country;
    private String postalCode;
    private String addressType; // SENDER / RECIPIENT
}