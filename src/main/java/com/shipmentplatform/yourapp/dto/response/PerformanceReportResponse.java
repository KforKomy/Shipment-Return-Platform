package com.shipmentplatform.yourapp.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PerformanceReportResponse(
        PeriodSummary period,
        long totalShipments,
        BigDecimal totalShippingSpend,
        BigDecimal averageCostPerShipment,
        double onTimeDeliveryRatePercent,
        double exceptionRatePercent,
        double returnRatePercent,
        List<CarrierBreakdownItem> carrierBreakdown
) {
    public record PeriodSummary(
            LocalDate from,
            LocalDate to
    ) {
    }

    public record CarrierBreakdownItem(
            String carrierCode,
            long shipmentsCount,
            BigDecimal totalSpend,
            double onTimeRatePercent,
            long claimsCount
    ) {
    }
}
