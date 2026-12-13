package com.shipmentplatform.yourapp.address.dto;

import com.shipmentplatform.yourapp.address.model.AddressType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAddressRequest(
        @NotBlank(message = "Label is required")
        @Size(max = 100, message = "Label must be at most 100 characters")
        String label,

        @NotBlank(message = "Contact name is required")
        @Size(max = 120, message = "Contact name must be at most 120 characters")
        String contactName,

        @NotBlank(message = "Phone is required")
        @Size(max = 30, message = "Phone must be at most 30 characters")
        String phone,

        @NotBlank(message = "Street is required")
        @Size(max = 200, message = "Street must be at most 200 characters")
        String street,

        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City must be at most 100 characters")
        String city,

        @NotBlank(message = "Postal code is required")
        @Size(max = 30, message = "Postal code must be at most 30 characters")
        String postalCode,

        @NotBlank(message = "Country is required")
        @Size(min = 2, max = 3, message = "Country must be a 2- or 3-letter ISO code")
        String country,

        @NotNull(message = "Address type is required")
        AddressType addressType
) {
}
