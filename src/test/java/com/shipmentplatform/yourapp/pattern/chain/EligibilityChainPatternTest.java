package com.shipmentplatform.yourapp.pattern.chain;

import com.shipmentplatform.yourapp.common.exception.BusinessRuleException;
import com.shipmentplatform.yourapp.shipment.integration.ShipmentInfo;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EligibilityChainPatternTest {

    private EligibilityChainFactory chainFactory;

    @BeforeEach
    void setUp() {
        chainFactory = new EligibilityChainFactory();
    }

    @Test
    void returnChain_shouldPassAllThreeChecksForEligibleShipment() {
        ShipmentInfo shipment = ShipmentInfo.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .status("DELIVERED")
                .deliveredAt(Instant.now().minus(3, ChronoUnit.DAYS))
                .containsHazmat(false)
                .itemIds(List.of(1L, 2L))
                .build();

        EligibilityContext context = EligibilityContext.builder()
                .operationType(EligibilityContext.OperationType.RETURN)
                .shipment(shipment)
                .requestedItemIds(List.of(1L))
                .build();

        chainFactory.buildReturnEligibilityChain().handle(context);

        assertThat(context.getPassedChecks()).containsExactly(
                "DELIVERED_STATUS_CHECK",
                "RETURN_WINDOW_14_DAYS",
                "NON_HAZMAT_CHECK"
        );
    }

    @Test
    void returnChain_shouldRejectUndeliveredShipment() {
        ShipmentInfo shipment = ShipmentInfo.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .status("IN_TRANSIT")
                .build();

        EligibilityContext context = EligibilityContext.builder()
                .operationType(EligibilityContext.OperationType.RETURN)
                .shipment(shipment)
                .requestedItemIds(List.of(1L))
                .build();

        assertThatThrownBy(() -> chainFactory.buildReturnEligibilityChain().handle(context))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("must be DELIVERED");
    }

    @Test
    void returnChain_shouldRejectExpiredReturnWindow() {
        ShipmentInfo shipment = ShipmentInfo.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .status("DELIVERED")
                .deliveredAt(Instant.now().minus(20, ChronoUnit.DAYS))
                .containsHazmat(false)
                .build();

        EligibilityContext context = EligibilityContext.builder()
                .operationType(EligibilityContext.OperationType.RETURN)
                .shipment(shipment)
                .requestedItemIds(List.of(1L))
                .build();

        assertThatThrownBy(() -> chainFactory.buildReturnEligibilityChain().handle(context))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("14 days has expired");

        assertThat(context.getPassedChecks()).containsExactly("DELIVERED_STATUS_CHECK");
    }

    @Test
    void returnChain_shouldRejectHazmatShipment() {
        ShipmentInfo shipment = ShipmentInfo.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .status("DELIVERED")
                .deliveredAt(Instant.now().minus(2, ChronoUnit.DAYS))
                .containsHazmat(true)
                .itemIds(List.of(1L))
                .build();

        EligibilityContext context = EligibilityContext.builder()
                .operationType(EligibilityContext.OperationType.RETURN)
                .shipment(shipment)
                .requestedItemIds(List.of(1L))
                .build();

        assertThatThrownBy(() -> chainFactory.buildReturnEligibilityChain().handle(context))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("hazardous materials");
    }

    @Test
    void claimChain_shouldGrantFullDeclaredValueWhenInsured() {
        ShipmentInfo shipment = ShipmentInfo.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .status("DELIVERED")
                .optionalServices(List.of("INSURANCE", "SIGNATURE_REQUIRED"))
                .totalDeclaredValue(new BigDecimal("120.00"))
                .build();

        EligibilityContext context = EligibilityContext.builder()
                .operationType(EligibilityContext.OperationType.CLAIM)
                .shipment(shipment)
                .claimType(ClaimType.DAMAGED)
                .claimedAmount(new BigDecimal("120.00"))
                .build();

        chainFactory.buildClaimEligibilityChain().handle(context);

        assertThat(context.isInsuredCoverage()).isTrue();
        assertThat(context.getMaxPayoutEligible()).isEqualByComparingTo("120.00");
    }

    @Test
    void claimChain_shouldCapUninsuredClaimAndSupportLostInTransitClaim() {
        ShipmentInfo shipment = ShipmentInfo.builder()
                .shipmentId(5002L)
                .trackingNumber("TRK-DHL-5002")
                .status("IN_TRANSIT")
                .optionalServices(List.of())
                .totalDeclaredValue(new BigDecimal("200.00"))
                .build();

        EligibilityContext context = EligibilityContext.builder()
                .operationType(EligibilityContext.OperationType.CLAIM)
                .shipment(shipment)
                .claimType(ClaimType.LOST)
                .claimedAmount(new BigDecimal("200.00"))
                .build();

        chainFactory.buildClaimEligibilityChain().handle(context);

        assertThat(context.isInsuredCoverage()).isFalse();
        assertThat(context.getMaxPayoutEligible()).isEqualByComparingTo("25.00");
        assertThat(context.getPassedChecks()).containsExactly(
                "LOST_SHIPMENT_DISPATCH_CHECK",
                "INSURANCE_COVERAGE_EVALUATED"
        );
    }
}