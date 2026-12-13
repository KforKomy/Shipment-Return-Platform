package com.shipmentplatform.yourapp.pattern;

import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import com.shipmentplatform.yourapp.pattern.strategy.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StrategyTest {

    private CarrierService svc(int days) {
        CarrierService s = new CarrierService();
        s.setBaseRate(new BigDecimal("10.00"));
        s.setPerKgRate(new BigDecimal("2.50"));
        s.setPerKmRate(new BigDecimal("0.10"));
        s.setEstimatedDeliveryDays(days);
        return s;
    }

    private PricingContext ctx(CarrierService s, String kg, String km, boolean city, boolean country) {
        return new PricingContext(s, new BigDecimal(kg), new BigDecimal(km), city, country);
    }

    @Test
    void weightStrategy_smallParcel_noTierDiscount() {
        PricingResult r = new WeightPricingStrategy().calculate(ctx(svc(3), "4", "100", false, true));
        assertEquals(new BigDecimal("10.00"), r.baseCost());
        assertEquals(new BigDecimal("10.00"), r.weightAndDistanceCost()); // 2.5 * 4
    }

    @Test
    void weightStrategy_heavyParcel_getsTierDiscount() {
        PricingResult r = new WeightPricingStrategy().calculate(ctx(svc(3), "20", "0", false, true));
        assertEquals(new BigDecimal("47.50"), r.weightAndDistanceCost()); // 2.5 * 20 * 0.95
    }

    @Test
    void zoneStrategy_scalesByZone() {
        ZoneDistanceStrategy z = new ZoneDistanceStrategy();
        PricingContext sameCity = ctx(svc(1), "2", "10", true, true);
        PricingContext intl = ctx(svc(1), "2", "10", false, false);
        assertEquals(new BigDecimal("6.00"), z.calculate(sameCity).weightAndDistanceCost());  // 5.0*1.0 + 1.0
        assertEquals(new BigDecimal("9.00"), z.calculate(intl).weightAndDistanceCost());      // 5.0*1.6 + 1.0
    }

    @Test
    void expressStrategy_appliesSpeedMultiplierToVariablePartOnly() {
        ExpressSpeedStrategy e = new ExpressSpeedStrategy(new WeightPricingStrategy());
        PricingResult nextDay = e.calculate(ctx(svc(1), "4", "0", false, true));
        PricingResult sameDay = e.calculate(ctx(svc(0), "4", "0", false, true));
        assertEquals(new BigDecimal("10.00"), nextDay.baseCost());
        assertEquals(new BigDecimal("15.00"), nextDay.weightAndDistanceCost()); // 10 * 1.5
        assertEquals(new BigDecimal("20.00"), sameDay.weightAndDistanceCost()); // 10 * 2.0
    }
}
