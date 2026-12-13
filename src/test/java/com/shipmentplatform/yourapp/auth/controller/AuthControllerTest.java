package com.shipmentplatform.yourapp.auth.controller;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.auth.dto.RegisterResponse;
import com.shipmentplatform.yourapp.auth.dto.UserResponse;
import com.shipmentplatform.yourapp.common.web.GlobalExceptionHandler;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.security.AuthRateLimitFilter;
import com.shipmentplatform.yourapp.security.JwtAuthenticationFilter;
import com.shipmentplatform.yourapp.security.JwtService;
import com.shipmentplatform.yourapp.security.SecurityConfig;
import com.shipmentplatform.yourapp.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, AdminUserController.class})
@Import({
        SecurityConfig.class,
        AuthRateLimitFilter.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        AppProperties.class,
        GlobalExceptionHandler.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AuthService authService;

    @Test
    void register_validRequest_returns201Envelope() throws Exception {
        when(authService.register(any()))
                .thenReturn(new RegisterResponse("65f1a2b3c4d5e6f7a8b9c0d1", "omar@store.com", Role.MERCHANT));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Omar Ahmed",
                                  "email": "omar@store.com",
                                  "password": "Password123!",
                                  "role": "MERCHANT",
                                  "companyName": "Nile Gadgets"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.data.userId").value("65f1a2b3c4d5e6f7a8b9c0d1"))
                .andExpect(jsonPath("$.data.role").value("MERCHANT"));
    }

    @Test
    void register_invalidInput_returns400ErrorEnvelope() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "",
                                  "email": "not-an-email",
                                  "password": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(400))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void logout_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(401));
    }

    @Test
    void adminCreateUser_customerToken_returns403_adminToken_returns201() throws Exception {
        User customer = User.builder().userId("65f1a2b3c4d5e6f7a8b9c010").email("cust@store.com").role(Role.CUSTOMER).build();
        User admin = User.builder().userId("65f1a2b3c4d5e6f7a8b9c001").email("admin@store.com").role(Role.ADMIN).build();

        String customerToken = jwtService.generateAccessToken(customer);
        String adminToken = jwtService.generateAccessToken(admin);

        String body = """
                {
                  "fullName": "Dispatcher One",
                  "email": "dispatch@store.com",
                  "password": "Password123!",
                  "role": "DISPATCHER"
                }
                """;

        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statusCode").value(403));

        when(authService.createPrivilegedUser(any()))
                .thenReturn(new UserResponse("65f1a2b3c4d5e6f7a8b9c200", "Dispatcher One", "dispatch@store.com", Role.DISPATCHER, null, null, true, Instant.now()));

        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("DISPATCHER"));
    }
}
