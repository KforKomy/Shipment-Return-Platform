package com.shipmentplatform.yourapp.pattern.strategy;

import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

/** Regional pricing: per-kg cost scaled by zone (same city / same country / international) + perKm * distance. */
@Component
public class ZoneDistanceStrategy implements PricingStrategy {

    private static final BigDecimal SAME_CITY = BigDecimal.ONE;
    private static final BigDecimal SAME_COUNTRY = new BigDecimal("1.15");
    private static final BigDecimal INTERNATIONAL = new BigDecimal("1.60");

    @Override
    public String name() { return "ZONE_DISTANCE"; }

    @Override
    public PricingResult calculate(PricingContext c) {
        CarrierService s = c.service();
        BigDecimal zone = c.sameCity() ? SAME_CITY : (c.sameCountry() ? SAME_COUNTRY : INTERNATIONAL);
        BigDecimal cost = s.getPerKgRate().multiply(c.chargeableWeightKg()).multiply(zone)
                .add(s.getPerKmRate().multiply(c.distanceKm()));
        return new PricingResult(Money.of(s.getBaseRate()), Money.of(cost));
    }
}
