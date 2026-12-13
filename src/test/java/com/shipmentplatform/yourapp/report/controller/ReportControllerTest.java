package com.shipmentplatform.yourapp.report.controller;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.report.dto.PerformanceReportResponse;
import com.shipmentplatform.yourapp.report.dto.PerformanceReportResponse.CarrierBreakdownItem;
import com.shipmentplatform.yourapp.report.dto.PerformanceReportResponse.PeriodSummary;
import com.shipmentplatform.yourapp.common.web.GlobalExceptionHandler;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.pattern.facade.PerformanceReportFacade;
import com.shipmentplatform.yourapp.security.AuthRateLimitFilter;
import com.shipmentplatform.yourapp.security.JwtAuthenticationFilter;
import com.shipmentplatform.yourapp.security.JwtService;
import com.shipmentplatform.yourapp.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ReportController.class)
@Import({
        SecurityConfig.class,
        AuthRateLimitFilter.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        AppProperties.class,
        GlobalExceptionHandler.class
})
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private PerformanceReportFacade performanceReportFacade;

    private String tokenFor(Role role) {
        User user = User.builder().userId("u1").email(role.name().toLowerCase() + "@store.com").role(role).build();
        return jwtService.generateAccessToken(user);
    }

    @Test
    void getPerformanceReport_merchant_returns200() throws Exception {
        PerformanceReportResponse report = new PerformanceReportResponse(
                new PeriodSummary(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 4)),
                10,
                new BigDecimal("250.00"),
                new BigDecimal("25.00"),
                90.0,
                10.0,
                0.0,
                List.of(new CarrierBreakdownItem("DHL_SIM", 10, new BigDecimal("250.00"), 90.0, 1))
        );

        when(performanceReportFacade.generatePerformanceReport(
                any(), eq(LocalDate.of(2026, 11, 1)), eq(LocalDate.of(2026, 12, 4)), eq("DHL_SIM")
        )).thenReturn(report);

        mockMvc.perform(get("/api/v1/reports/performance")
                        .header("Authorization", "Bearer " + tokenFor(Role.MERCHANT))
                        .param("fromDate", "2026-11-01")
                        .param("toDate", "2026-12-04")
                        .param("carrierCode", "DHL_SIM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalShipments").value(10))
                .andExpect(jsonPath("$.data.carrierBreakdown[0].carrierCode").value("DHL_SIM"));
    }

    @Test
    void getPerformanceReport_customer_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/reports/performance")
                        .header("Authorization", "Bearer " + tokenFor(Role.CUSTOMER))
                        .param("fromDate", "2026-11-01")
                        .param("toDate", "2026-12-04"))
                .andExpect(status().isForbidden());
    }
}
