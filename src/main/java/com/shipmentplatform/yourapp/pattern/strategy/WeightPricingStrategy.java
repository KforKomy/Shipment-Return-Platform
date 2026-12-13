package com.shipmentplatform.yourapp.pattern.strategy;

import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

/** Standard ground pricing: base + perKg * chargeable weight, with a bulk weight-tier discount on the per-kg rate. */
@Component
public class WeightPricingStrategy implements PricingStrategy {

    private static final BigDecimal TIER_1_MAX = new BigDecimal("10");
    private static final BigDecimal TIER_2_MAX = new BigDecimal("30");

    @Override
    public String name() { return "WEIGHT"; }

    @Override
    public PricingResult calculate(PricingContext c) {
        CarrierService s = c.service();
        BigDecimal weightCost = s.getPerKgRate()
                .multiply(c.chargeableWeightKg())
                .multiply(tierMultiplier(c.chargeableWeightKg()));
        return new PricingResult(Money.of(s.getBaseRate()), Money.of(weightCost));
    }

    static BigDecimal tierMultiplier(BigDecimal weightKg) {
        if (weightKg.compareTo(TIER_1_MAX) <= 0) return BigDecimal.ONE;
        if (weightKg.compareTo(TIER_2_MAX) <= 0) return new BigDecimal("0.95");
        return new BigDecimal("0.90");
    }
}
