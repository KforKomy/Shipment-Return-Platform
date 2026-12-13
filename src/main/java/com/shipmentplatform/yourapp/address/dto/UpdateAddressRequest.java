package com.shipmentplatform.yourapp.address.dto;

import com.shipmentplatform.yourapp.address.model.AddressType;
import jakarta.validation.constraints.Size;

public record UpdateAddressRequest(
        @Size(max = 100, message = "Label must be at most 100 characters")
        String label,

        @Size(max = 120, message = "Contact name must be at most 120 characters")
        String contactName,

        @Size(max = 30, message = "Phone must be at most 30 characters")
        String phone,

        @Size(max = 200, message = "Street must be at most 200 characters")
        String street,

        @Size(max = 100, message = "City must be at most 100 characters")
        String city,

        @Size(max = 30, message = "Postal code must be at most 30 characters")
        String postalCode,

        @Size(min = 2, max = 3, message = "Country must be a 2- or 3-letter ISO code")
        String country,

        AddressType addressType
) {
}
