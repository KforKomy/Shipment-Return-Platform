package com.shipmentplatform.yourapp.common.web;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.security.AuthRateLimitFilter;
import com.shipmentplatform.yourapp.security.JwtAuthenticationFilter;
import com.shipmentplatform.yourapp.security.JwtService;
import com.shipmentplatform.yourapp.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
@Import({
        SecurityConfig.class,
        AuthRateLimitFilter.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        AppProperties.class
})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthReturnsUp() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }
}
