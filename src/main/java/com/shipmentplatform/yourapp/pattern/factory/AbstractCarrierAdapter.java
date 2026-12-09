package com.shipmentplatform.yourapp.pattern.factory;

import com.shipmentplatform.yourapp.pattern.strategy.WeightPricingStrategy;
import com.shipmentplatform.yourapp.pattern.strategy.ZoneDistanceStrategy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Shared behaviour for concrete adapters. */
abstract class AbstractCarrierAdapter implements CarrierAdapter {

    protected final WeightPricingStrategy weightStrategy;
    protected final ZoneDistanceStrategy zoneStrategy;

    protected AbstractCarrierAdapter(WeightPricingStrategy weightStrategy, ZoneDistanceStrategy zoneStrategy) {
        this.weightStrategy = weightStrategy;
        this.zoneStrategy = zoneStrategy;
    }

    /** cm^3 per kg used to compute volumetric weight. */
    protected abstract BigDecimal volumetricDivisor();

    @Override
    public BigDecimal chargeableWeightKg(BigDecimal weightKg, BigDecimal l, BigDecimal w, BigDecimal h) {
        BigDecimal volumetric = l.multiply(w).multiply(h).divide(volumetricDivisor(), 3, RoundingMode.HALF_UP);
        return weightKg.max(volumetric);
    }

    protected static String norm(String s) { return s == null ? "" : s.trim().toUpperCase(Locale.ROOT); }

    protected static String cityCode(String city) {
        String c = norm(city).replaceAll("[^A-Z]", "");
        return c.length() >= 3 ? c.substring(0, 3) : (c + "XXX").substring(0, 3);
    }
}
