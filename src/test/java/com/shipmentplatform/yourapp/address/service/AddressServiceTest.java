package com.shipmentplatform.yourapp.address.service;

import com.shipmentplatform.yourapp.address.dto.CreateAddressRequest;
import com.shipmentplatform.yourapp.address.dto.UpdateAddressRequest;
import com.shipmentplatform.yourapp.address.dto.AddressResponse;
import com.shipmentplatform.yourapp.common.web.ForbiddenException;
import com.shipmentplatform.yourapp.common.web.NotFoundException;
import com.shipmentplatform.yourapp.address.model.Address;
import com.shipmentplatform.yourapp.address.model.AddressType;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.address.repository.AddressRepository;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private AddressRepository addressRepository;

    @InjectMocks
    private AddressService addressService;

    private final AuthenticatedUser merchantUser = new AuthenticatedUser("user-1", "merchant@store.com", Role.MERCHANT);
    private final AuthenticatedUser otherUser = new AuthenticatedUser("user-2", "other@store.com", Role.CUSTOMER);
    private final AuthenticatedUser adminUser = new AuthenticatedUser("admin-1", "admin@store.com", Role.ADMIN);

    @Test
    void createAddress_savesWithTrimmedFieldsAndNormalizedCountry() {
        CreateAddressRequest request = new CreateAddressRequest(
                " Main Warehouse ",
                " Omar Ahmed ",
                " +201001234567 ",
                " 15 Tahrir St ",
                " Cairo ",
                " 11511 ",
                "eg",
                AddressType.SENDER
        );

        when(addressRepository.save(any(Address.class))).thenAnswer(inv -> {
            Address a = inv.getArgument(0);
            a.setAddressId("addr-1");
            return a;
        });

        AddressResponse response = addressService.createAddress(merchantUser, request);

        assertThat(response.addressId()).isEqualTo("addr-1");
        assertThat(response.userId()).isEqualTo("user-1");
        assertThat(response.country()).isEqualTo("EG");
        assertThat(response.label()).isEqualTo("Main Warehouse");
    }

    @Test
    void listAddresses_filtersByTypeAndSearch() {
        Address a1 = Address.builder()
                .addressId("addr-1").userId("user-1").city("Cairo").contactName("Omar Ahmed")
                .addressType(AddressType.SENDER).build();
        Address a2 = Address.builder()
                .addressId("addr-2").userId("user-1").city("Alexandria").contactName("Sara Ali")
                .addressType(AddressType.SENDER).build();

        when(addressRepository.findByUserIdAndAddressTypeOrderByCreatedAtDesc("user-1", AddressType.SENDER))
                .thenReturn(List.of(a1, a2));

        List<AddressResponse> result = addressService.listAddresses(merchantUser, AddressType.SENDER, "cairo");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().addressId()).isEqualTo("addr-1");
    }

    @Test
    void updateAddress_nonOwnerNonAdmin_throwsForbidden() {
        Address existing = Address.builder().addressId("addr-1").userId("user-1").city("Cairo").build();
        when(addressRepository.findById("addr-1")).thenReturn(Optional.of(existing));

        UpdateAddressRequest patch = new UpdateAddressRequest("New Label", null, null, null, null, null, null, null);

        assertThatThrownBy(() -> addressService.updateAddress(otherUser, "addr-1", patch))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void deleteAddress_adminCanDeleteAnyUsersAddress() {
        Address existing = Address.builder().addressId("addr-1").userId("user-1").build();
        when(addressRepository.findById("addr-1")).thenReturn(Optional.of(existing));

        addressService.deleteAddress(adminUser, "addr-1");

        verify(addressRepository).delete(existing);
    }

    @Test
    void deleteAddress_missingId_throwsNotFound() {
        when(addressRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.deleteAddress(merchantUser, "missing"))
                .isInstanceOf(NotFoundException.class);
    }
}
