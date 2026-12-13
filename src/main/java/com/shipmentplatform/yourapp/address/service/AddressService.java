package com.shipmentplatform.yourapp.address.service;

import com.shipmentplatform.yourapp.address.dto.CreateAddressRequest;
import com.shipmentplatform.yourapp.address.dto.UpdateAddressRequest;
import com.shipmentplatform.yourapp.address.dto.AddressResponse;
import com.shipmentplatform.yourapp.common.web.BadRequestException;
import com.shipmentplatform.yourapp.common.web.ForbiddenException;
import com.shipmentplatform.yourapp.common.web.NotFoundException;
import com.shipmentplatform.yourapp.address.model.Address;
import com.shipmentplatform.yourapp.address.model.AddressType;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.address.repository.AddressRepository;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;

    public AddressResponse createAddress(AuthenticatedUser currentUser, CreateAddressRequest request) {
        Address address = Address.builder()
                .userId(currentUser.userId())
                .label(request.label().trim())
                .contactName(request.contactName().trim())
                .phone(request.phone().trim())
                .street(request.street().trim())
                .city(request.city().trim())
                .postalCode(request.postalCode().trim())
                .country(request.country().trim().toUpperCase(Locale.ROOT))
                .addressType(request.addressType())
                .build();

        return AddressResponse.from(addressRepository.save(address));
    }

    public List<AddressResponse> listAddresses(
            AuthenticatedUser currentUser,
            AddressType type,
            String search
    ) {
        boolean isAdmin = currentUser.role() == Role.ADMIN;
        List<Address> addresses;
        if (isAdmin) {
            addresses = type != null
                    ? addressRepository.findByAddressTypeOrderByCreatedAtDesc(type)
                    : addressRepository.findAllByOrderByCreatedAtDesc();
        } else {
            addresses = type != null
                    ? addressRepository.findByUserIdAndAddressTypeOrderByCreatedAtDesc(currentUser.userId(), type)
                    : addressRepository.findByUserIdOrderByCreatedAtDesc(currentUser.userId());
        }

        String normalizedSearch = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        return addresses.stream()
                .filter(addr -> normalizedSearch.isEmpty() || matchesSearch(addr, normalizedSearch))
                .map(AddressResponse::from)
                .toList();
    }

    public AddressResponse updateAddress(
            AuthenticatedUser currentUser,
            String addressId,
            UpdateAddressRequest request
    ) {
        Address address = findOwnedOrAdminAddress(currentUser, addressId);

        if (request.label() != null) {
            address.setLabel(requireNonBlank(request.label(), "Label"));
        }
        if (request.contactName() != null) {
            address.setContactName(requireNonBlank(request.contactName(), "Contact name"));
        }
        if (request.phone() != null) {
            address.setPhone(requireNonBlank(request.phone(), "Phone"));
        }
        if (request.street() != null) {
            address.setStreet(requireNonBlank(request.street(), "Street"));
        }
        if (request.city() != null) {
            address.setCity(requireNonBlank(request.city(), "City"));
        }
        if (request.postalCode() != null) {
            address.setPostalCode(requireNonBlank(request.postalCode(), "Postal code"));
        }
        if (request.country() != null) {
            address.setCountry(requireNonBlank(request.country(), "Country").toUpperCase(Locale.ROOT));
        }
        if (request.addressType() != null) {
            address.setAddressType(request.addressType());
        }

        return AddressResponse.from(addressRepository.save(address));
    }

    public void deleteAddress(AuthenticatedUser currentUser, String addressId) {
        Address address = findOwnedOrAdminAddress(currentUser, addressId);
        addressRepository.delete(address);
    }

    private Address findOwnedOrAdminAddress(AuthenticatedUser currentUser, String addressId) {
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new NotFoundException("Address not found"));

        boolean isAdmin = currentUser.role() == Role.ADMIN;
        boolean isOwner = currentUser.userId().equals(address.getUserId());
        if (!isAdmin && !isOwner) {
            throw new ForbiddenException("You do not have permission to access this address");
        }
        return address;
    }

    private boolean matchesSearch(Address address, String normalizedSearch) {
        return containsIgnoreCase(address.getCity(), normalizedSearch)
                || containsIgnoreCase(address.getContactName(), normalizedSearch);
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private String requireNonBlank(String value, String fieldName) {
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new BadRequestException(fieldName + " cannot be blank");
        }
        return trimmed;
    }
}
