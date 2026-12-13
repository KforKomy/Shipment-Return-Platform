package com.shipmentplatform.yourapp.pattern.facade;

import com.shipmentplatform.yourapp.report.dto.PerformanceReportResponse;
import com.shipmentplatform.yourapp.report.dto.PerformanceReportResponse.CarrierBreakdownItem;
import com.shipmentplatform.yourapp.report.dto.PerformanceReportResponse.PeriodSummary;
import com.shipmentplatform.yourapp.common.web.BadRequestException;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import com.shipmentplatform.yourapp.shipment.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * GoF Facade Pattern (Facade): Provides a unified interface over date-range validation,
 * shipment querying, KPI aggregation, and carrier breakdown formatting for performance reports.
 */
@Service
@RequiredArgsConstructor
public class PerformanceReportFacade {

    private final ShipmentRepository shipmentRepository;

    public PerformanceReportResponse generatePerformanceReport(
            AuthenticatedUser currentUser,
            LocalDate fromDate,
            LocalDate toDate,
            String carrierCode
    ) {
        validateDateRange(fromDate, toDate);
        List<Shipment> shipments = fetchShipments(currentUser, fromDate, toDate, carrierCode);
        return aggregateReport(fromDate, toDate, shipments);
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null) {
            throw new BadRequestException("Both fromDate and toDate are required");
        }
        if (fromDate.isAfter(toDate)) {
            throw new BadRequestException("fromDate must not be after toDate");
        }
    }

    private List<Shipment> fetchShipments(
            AuthenticatedUser currentUser,
            LocalDate fromDate,
            LocalDate toDate,
            String carrierCode
    ) {
        Instant fromInstant = fromDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant toInstant = toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);

        String normalizedCarrier = (carrierCode != null && !carrierCode.isBlank()) ? carrierCode.trim() : null;
        boolean isAdmin = currentUser.role() == Role.ADMIN;

        if (isAdmin) {
            return normalizedCarrier != null
                    ? shipmentRepository.findByCreatedAtBetweenAndCarrierCode(fromInstant, toInstant, normalizedCarrier)
                    : shipmentRepository.findByCreatedAtBetween(fromInstant, toInstant);
        }

        return normalizedCarrier != null
                ? shipmentRepository.findByCreatedByAndCreatedAtBetweenAndCarrierCode(
                        currentUser.email(), fromInstant, toInstant, normalizedCarrier)
                : shipmentRepository.findByCreatedByAndCreatedAtBetween(currentUser.email(), fromInstant, toInstant);
    }

    private PerformanceReportResponse aggregateReport(
            LocalDate fromDate,
            LocalDate toDate,
            List<Shipment> shipments
    ) {
        long totalShipments = shipments.size();
        BigDecimal totalSpend = sumCosts(shipments);
        BigDecimal avgCost = totalShipments == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : totalSpend.divide(BigDecimal.valueOf(totalShipments), 2, RoundingMode.HALF_UP);

        long onTimeCount = shipments.stream()
                .filter(s -> s.getStatus() == ShipmentStatus.DELIVERED)
                .count();
        long exceptionCount = shipments.stream()
                .filter(s -> s.getStatus() == ShipmentStatus.EXCEPTION)
                .count();
        long returnedCount = shipments.stream()
                .filter(s -> s.getStatus() == ShipmentStatus.RETURNED)
                .count();

        List<CarrierBreakdownItem> breakdown = formatCarrierBreakdown(shipments);

        return new PerformanceReportResponse(
                new PeriodSummary(fromDate, toDate),
                totalShipments,
                totalSpend,
                avgCost,
                toPercent(onTimeCount, totalShipments),
                toPercent(exceptionCount, totalShipments),
                toPercent(returnedCount, totalShipments),
                breakdown
        );
    }

    private List<CarrierBreakdownItem> formatCarrierBreakdown(List<Shipment> shipments) {
        Map<String, List<Shipment>> byCarrier = shipments.stream()
                .collect(Collectors.groupingBy(
                        s -> s.getCarrierCode() != null ? s.getCarrierCode() : "UNKNOWN"
                ));

        return byCarrier.entrySet().stream()
                .map(entry -> {
                    List<Shipment> carrierShipments = entry.getValue();
                    long count = carrierShipments.size();
                    BigDecimal spend = sumCosts(carrierShipments);
                    long onTime = carrierShipments.stream()
                            .filter(s -> s.getStatus() == ShipmentStatus.DELIVERED)
                            .count();
                    long claims = carrierShipments.stream()
                            .filter(s -> s.getStatus() == ShipmentStatus.EXCEPTION)
                            .count();
                    return new CarrierBreakdownItem(
                            entry.getKey(),
                            count,
                            spend,
                            toPercent(onTime, count),
                            claims
                    );
                })
                .sorted(Comparator.comparingLong(CarrierBreakdownItem::shipmentsCount).reversed()
                        .thenComparing(CarrierBreakdownItem::carrierCode))
                .toList();
    }

    private BigDecimal sumCosts(List<Shipment> shipments) {
        return shipments.stream()
                .map(s -> s.getTotalCost() != null ? s.getTotalCost() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private double toPercent(long numerator, long denominator) {
        if (denominator == 0) {
            return 0.0;
        }
        return BigDecimal.valueOf((double) numerator * 100.0 / denominator)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
