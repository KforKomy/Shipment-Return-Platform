package com.shipmentplatform.yourapp.address.controller;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.address.dto.AddressResponse;
import com.shipmentplatform.yourapp.common.web.ForbiddenException;
import com.shipmentplatform.yourapp.common.web.GlobalExceptionHandler;
import com.shipmentplatform.yourapp.address.model.AddressType;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.security.AuthRateLimitFilter;
import com.shipmentplatform.yourapp.security.JwtAuthenticationFilter;
import com.shipmentplatform.yourapp.security.JwtService;
import com.shipmentplatform.yourapp.security.SecurityConfig;
import com.shipmentplatform.yourapp.address.service.AddressService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AddressController.class)
@Import({
        SecurityConfig.class,
        AuthRateLimitFilter.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        AppProperties.class,
        GlobalExceptionHandler.class
})
class AddressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AddressService addressService;

    private String tokenFor(Role role, String userId) {
        User user = User.builder().userId(userId).email(role.name().toLowerCase() + "@store.com").role(role).build();
        return jwtService.generateAccessToken(user);
    }

    @Test
    void createAddress_merchant_returns201() throws Exception {
        AddressResponse response = new AddressResponse(
                "addr-1", "u1", "Main Warehouse", "Omar Ahmed", "+201001234567",
                "15 Tahrir St", "Cairo", "11511", "EG", AddressType.SENDER, Instant.now(), Instant.now()
        );
        when(addressService.createAddress(any(), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + tokenFor(Role.MERCHANT, "u1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Main Warehouse",
                                  "contactName": "Omar Ahmed",
                                  "phone": "+201001234567",
                                  "street": "15 Tahrir St",
                                  "city": "Cairo",
                                  "postalCode": "11511",
                                  "country": "EG",
                                  "addressType": "SENDER"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.addressId").value("addr-1"));
    }

    @Test
    void createAddress_dispatcher_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + tokenFor(Role.DISPATCHER, "d1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Warehouse",
                                  "contactName": "Dispatcher",
                                  "phone": "+201001234567",
                                  "street": "15 Tahrir St",
                                  "city": "Cairo",
                                  "postalCode": "11511",
                                  "country": "EG",
                                  "addressType": "SENDER"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void listAddresses_returns200() throws Exception {
        AddressResponse response = new AddressResponse(
                "addr-1", "u1", "Main Warehouse", "Omar Ahmed", "+201001234567",
                "15 Tahrir St", "Cairo", "11511", "EG", AddressType.SENDER, Instant.now(), Instant.now()
        );
        when(addressService.listAddresses(any(), eq(AddressType.SENDER), eq("Cairo")))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/addresses")
                        .header("Authorization", "Bearer " + tokenFor(Role.CUSTOMER, "u1"))
                        .param("type", "SENDER")
                        .param("search", "Cairo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].city").value("Cairo"));
    }

    @Test
    void patchAndDeleteAddress_nonOwner_returns403() throws Exception {
        when(addressService.updateAddress(any(), eq("addr-1"), any()))
                .thenThrow(new ForbiddenException("You do not have permission to access this address"));
        doThrow(new ForbiddenException("You do not have permission to access this address"))
                .when(addressService).deleteAddress(any(), eq("addr-1"));

        String token = tokenFor(Role.CUSTOMER, "other-user");

        mockMvc.perform(patch("/api/v1/addresses/addr-1")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\": \"Giza\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/addresses/addr-1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
