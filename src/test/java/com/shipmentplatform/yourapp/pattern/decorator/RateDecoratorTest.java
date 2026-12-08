package com.shipmentplatform.yourapp.pattern.decorator;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RateDecoratorTest {

    private final RateDecoratorService decoratorService = new RateDecoratorService();

    @Test
    void baseRateWithoutOptionalServices() {
        RateCalculator calculator = decoratorService.applyOptionalServices(
                new BigDecimal("10.00"),
                new BigDecimal("12.50"),
                List.of()
        );

        assertEquals(new BigDecimal("10.00"), calculator.getBaseCost());
        assertEquals(new BigDecimal("12.50"), calculator.getWeightAndDistanceCost());
        assertEquals(new BigDecimal("0.00"), calculator.getOptionalServicesCost());
        assertEquals(new BigDecimal("22.50"), calculator.getTotalPrice());
        assertEquals("EGP", calculator.getCurrency());
        assertTrue(calculator.getAppliedServices().isEmpty());
    }

    @Test
    void allThreeOptionalServicesMatchApiSpecExample() {
        RateCalculator calculator = decoratorService.applyOptionalServices(
                new BigDecimal("10.00"),
                new BigDecimal("12.50"),
                List.of("INSURANCE", "SIGNATURE_REQUIRED", "FRAGILE_HANDLING")
        );

        assertEquals(new BigDecimal("7.50"), calculator.getOptionalServicesCost());
        assertEquals(new BigDecimal("30.00"), calculator.getTotalPrice());
        assertEquals(List.of("INSURANCE", "SIGNATURE_REQUIRED", "FRAGILE_HANDLING"),
                calculator.getAppliedServices());
    }

    @Test
    void insuranceUsesTwoPercentWhenHigherThanMinimumFee() {
        RateCalculator calculator = decoratorService.applyOptionalServices(
                new BigDecimal("15.00"),
                new BigDecimal("20.00"),
                List.of("INSURANCE"),
                new BigDecimal("500.00")
        );

        // 2% of 500.00 = 10.00
        assertEquals(new BigDecimal("10.00"), calculator.getOptionalServicesCost());
        assertEquals(new BigDecimal("45.00"), calculator.getTotalPrice());
    }

    @Test
    void duplicateOptionalServicesAreOnlyChargedOnce() {
        RateCalculator calculator = decoratorService.applyOptionalServices(
                new BigDecimal("10.00"),
                new BigDecimal("10.00"),
                List.of("FRAGILE_HANDLING", "fragile_handling")
        );

        assertEquals(new BigDecimal("2.50"), calculator.getOptionalServicesCost());
        assertEquals(new BigDecimal("22.50"), calculator.getTotalPrice());
    }

    @Test
    void invalidOptionalServiceThrowsException() {
        assertThrows(IllegalArgumentException.class, () ->
                decoratorService.applyOptionalServices(
                        new BigDecimal("10.00"),
                        new BigDecimal("10.00"),
                        List.of("INVALID_ADDON")
                )
        );
    }
}