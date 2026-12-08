package com.shipmentplatform.yourapp.pattern.decorator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Concrete Component holding the carrier's base shipping cost
 * before any optional add-on services are applied.
 */
public class BaseRateCalculator implements RateCalculator {

    private final BigDecimal baseCost;
    private final BigDecimal weightAndDistanceCost;
    private final String currency;

    public BaseRateCalculator(BigDecimal baseCost, BigDecimal weightAndDistanceCost) {
        this(baseCost, weightAndDistanceCost, "EGP");
    }

    public BaseRateCalculator(BigDecimal baseCost, BigDecimal weightAndDistanceCost, String currency) {
        if (baseCost == null || baseCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Base cost must be non-negative");
        }
        if (weightAndDistanceCost == null || weightAndDistanceCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Weight and distance cost must be non-negative");
        }
        this.baseCost = baseCost.setScale(2, RoundingMode.HALF_UP);
        this.weightAndDistanceCost = weightAndDistanceCost.setScale(2, RoundingMode.HALF_UP);
        this.currency = (currency == null || currency.isBlank()) ? "EGP" : currency.toUpperCase();
    }

    @Override
    public BigDecimal getBaseCost() {
        return baseCost;
    }

    @Override
    public BigDecimal getWeightAndDistanceCost() {
        return weightAndDistanceCost;
    }

    @Override
    public BigDecimal getOptionalServicesCost() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal getTotalPrice() {
        return baseCost.add(weightAndDistanceCost).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String getCurrency() {
        return currency;
    }

    @Override
    public List<String> getAppliedServices() {
        return List.of();
    }
}