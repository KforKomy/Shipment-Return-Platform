package com.shipmentplatform.yourapp.dto.response;

import com.shipmentplatform.yourapp.model.Address;
import com.shipmentplatform.yourapp.model.AddressType;

import java.time.Instant;

public record AddressResponse(
        String addressId,
        String userId,
        String label,
        String contactName,
        String phone,
        String street,
        String city,
        String postalCode,
        String country,
        AddressType addressType,
        Instant createdAt,
        Instant updatedAt
) {
    public static AddressResponse from(Address address) {
        return new AddressResponse(
                address.getAddressId(),
                address.getUserId(),
                address.getLabel(),
                address.getContactName(),
                address.getPhone(),
                address.getStreet(),
                address.getCity(),
                address.getPostalCode(),
                address.getCountry(),
                address.getAddressType(),
                address.getCreatedAt(),
                address.getUpdatedAt()
        );
    }
}
