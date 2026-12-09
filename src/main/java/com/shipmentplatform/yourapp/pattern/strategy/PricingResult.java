package com.shipmentplatform.yourapp.pattern.strategy;

import java.math.BigDecimal;

public record PricingResult(BigDecimal baseCost, BigDecimal weightAndDistanceCost) {
    public BigDecimal total() { return Money.of(baseCost.add(weightAndDistanceCost)); }
}
