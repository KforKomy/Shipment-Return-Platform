package com.shipmentplatform.yourapp.pattern.strategy;

import java.math.BigDecimal;

/**
 * Priority pricing: wraps another strategy and applies a speed multiplier to its
 * weight/distance portion (same-day x2.00, next-day x1.50, 2-day x1.25, otherwise x1.00).
 * Built by the CarrierAdapters (not a Spring bean) because the delegate differs per carrier.
 */
public class ExpressSpeedStrategy implements PricingStrategy {

    private final PricingStrategy delegate;

    public ExpressSpeedStrategy(PricingStrategy delegate) { this.delegate = delegate; }

    @Override
    public String name() { return "EXPRESS_SPEED(" + delegate.name() + ")"; }

    @Override
    public PricingResult calculate(PricingContext c) {
        PricingResult r = delegate.calculate(c);
        BigDecimal m = multiplierFor(c.service().getEstimatedDeliveryDays());
        return new PricingResult(r.baseCost(), Money.of(r.weightAndDistanceCost().multiply(m)));
    }

    static BigDecimal multiplierFor(int estimatedDays) {
        return switch (estimatedDays) {
            case 0 -> new BigDecimal("2.00");
            case 1 -> new BigDecimal("1.50");
            case 2 -> new BigDecimal("1.25");
            default -> BigDecimal.ONE;
        };
    }
}
