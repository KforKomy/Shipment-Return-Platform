package com.shipmentplatform.yourapp.tracking.controller;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.tracking.dto.BulkTrackingImportResponse;
import com.shipmentplatform.yourapp.tracking.dto.TrackingEventResponse;
import com.shipmentplatform.yourapp.tracking.dto.TrackingTimelineResponse;
import com.shipmentplatform.yourapp.common.web.ConflictException;
import com.shipmentplatform.yourapp.common.web.GlobalExceptionHandler;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.security.AuthRateLimitFilter;
import com.shipmentplatform.yourapp.security.JwtAuthenticationFilter;
import com.shipmentplatform.yourapp.security.JwtService;
import com.shipmentplatform.yourapp.security.SecurityConfig;
import com.shipmentplatform.yourapp.tracking.service.TrackingService;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TrackingController.class)
@Import({
        SecurityConfig.class,
        AuthRateLimitFilter.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        AppProperties.class,
        GlobalExceptionHandler.class
})
class TrackingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TrackingService trackingService;

    private String tokenFor(Role role) {
        User user = User.builder().userId("u1").email(role.name().toLowerCase() + "@store.com").role(role).build();
        return jwtService.generateAccessToken(user);
    }

    @Test
    void recordEvent_dispatcher_returns201() throws Exception {
        TrackingEventResponse response = new TrackingEventResponse(
                "evt-1", "TRK-DHL-100", ShipmentStatus.EXCEPTION, "EXCEPTION",
                "ADDRESS_INCOMPLETE", "Cairo Hub", "Missing apt", Instant.now()
        );
        when(trackingService.recordSingleEvent(eq("TRK-DHL-100"), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/tracking/TRK-DHL-100/events")
                        .header("Authorization", "Bearer " + tokenFor(Role.DISPATCHER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventType": "EXCEPTION",
                                  "subStatus": "ADDRESS_INCOMPLETE",
                                  "location": "Cairo Hub",
                                  "description": "Missing apt"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.currentState").value("EXCEPTION"));
    }

    @Test
    void recordEvent_customer_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/tracking/TRK-DHL-100/events")
                        .header("Authorization", "Bearer " + tokenFor(Role.CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"IN_TRANSIT\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void recordEvent_illegalTransition_returns409() throws Exception {
        when(trackingService.recordSingleEvent(eq("TRK-DHL-100"), any()))
                .thenThrow(new ConflictException("Illegal state transition from DELIVERED to IN_TRANSIT"));

        mockMvc.perform(post("/api/v1/tracking/TRK-DHL-100/events")
                        .header("Authorization", "Bearer " + tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"IN_TRANSIT\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void bulkImportEvents_dispatcher_returns200() throws Exception {
        when(trackingService.importEvents(any()))
                .thenReturn(new BulkTrackingImportResponse(1, 1, 0, List.of(), List.of()));

        mockMvc.perform(post("/api/v1/tracking/events/import")
                        .header("Authorization", "Bearer " + tokenFor(Role.DISPATCHER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "events": [
                                    {
                                      "trackingNumber": "TRK-DHL-100",
                                      "eventType": "IN_TRANSIT",
                                      "location": "Alexandria Hub",
                                      "description": "Departed"
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.importedCount").value(1));
    }

    @Test
    void getTimeline_authenticated_returns200() throws Exception {
        when(trackingService.getTimeline("TRK-DHL-100"))
                .thenReturn(new TrackingTimelineResponse("TRK-DHL-100", ShipmentStatus.IN_TRANSIT, false, List.of()));

        mockMvc.perform(get("/api/v1/tracking/TRK-DHL-100")
                        .header("Authorization", "Bearer " + tokenFor(Role.CUSTOMER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trackingNumber").value("TRK-DHL-100"));
    }
}
