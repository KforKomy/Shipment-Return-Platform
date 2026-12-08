package com.shipmentplatform.yourapp.pattern.facade;

import com.shipmentplatform.yourapp.dto.response.PerformanceReportResponse;
import com.shipmentplatform.yourapp.exception.BadRequestException;
import com.shipmentplatform.yourapp.model.Role;
import com.shipmentplatform.yourapp.model.Shipment;
import com.shipmentplatform.yourapp.model.ShipmentStatus;
import com.shipmentplatform.yourapp.repository.ShipmentRepository;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerformanceReportFacadeTest {

    @Mock
    private ShipmentRepository shipmentRepository;

    @InjectMocks
    private PerformanceReportFacade facade;

    private final AuthenticatedUser merchant = new AuthenticatedUser("m1", "m@store.com", Role.MERCHANT);
    private final AuthenticatedUser admin = new AuthenticatedUser("a1", "a@store.com", Role.ADMIN);

    @Test
    void generatePerformanceReport_aggregatesMetricsAndCarrierBreakdown() {
        List<Shipment> shipments = List.of(
                Shipment.builder().carrierCode("DHL_SIM").totalCost(new BigDecimal("30.00"))
                        .status(ShipmentStatus.DELIVERED).deliveredOnTime(true).build(),
                Shipment.builder().carrierCode("DHL_SIM").totalCost(new BigDecimal("20.00"))
                        .status(ShipmentStatus.EXCEPTION).deliveredOnTime(false).hasClaim(true).build(),
                Shipment.builder().carrierCode("ARAMEX_SIM").totalCost(new BigDecimal("10.00"))
                        .status(ShipmentStatus.RETURNED).deliveredOnTime(false).returned(true).build()
        );

        when(shipmentRepository.findByUserIdAndCreatedAtBetween(eq("m1"), any(), any()))
                .thenReturn(shipments);

        PerformanceReportResponse report = facade.generatePerformanceReport(
                merchant, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 4), null
        );

        assertThat(report.totalShipments()).isEqualTo(3);
        assertThat(report.totalShippingSpend()).isEqualByComparingTo("60.00");
        assertThat(report.averageCostPerShipment()).isEqualByComparingTo("20.00");
        assertThat(report.onTimeDeliveryRatePercent()).isEqualTo(33.3);
        assertThat(report.exceptionRatePercent()).isEqualTo(33.3);
        assertThat(report.returnRatePercent()).isEqualTo(33.3);
        assertThat(report.carrierBreakdown()).hasSize(2);
        assertThat(report.carrierBreakdown().getFirst().carrierCode()).isEqualTo("DHL_SIM");
        assertThat(report.carrierBreakdown().getFirst().claimsCount()).isEqualTo(1);
    }

    @Test
    void generatePerformanceReport_invalidDateRange_throwsBadRequest() {
        assertThatThrownBy(() -> facade.generatePerformanceReport(
                admin, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 11, 1), null
        )).isInstanceOf(BadRequestException.class);
    }
}
