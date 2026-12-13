package com.shipmentplatform.yourapp.pattern.factory;

import com.shipmentplatform.yourapp.address.model.Address;
import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import com.shipmentplatform.yourapp.pattern.strategy.*;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.Set;

@Component
public class AramexAdapter extends AbstractCarrierAdapter {

    public static final String CODE = "ARAMEX_SIM";
    private static final Set<String> PICKUP_CITIES = Set.of("CAIRO", "GIZA", "ALEXANDRIA");

    private final PricingStrategy expressZone;

    public AramexAdapter(WeightPricingStrategy weight, ZoneDistanceStrategy zone) {
        super(weight, zone);
        this.expressZone = new ExpressSpeedStrategy(zone);
    }

    @Override public String getCarrierCode() { return CODE; }
    @Override public String getLabelFormat() { return "ARAMEX_A6_PDF"; }
    @Override protected BigDecimal volumetricDivisor() { return new BigDecimal("6000"); }
    @Override public BigDecimal getMaxPickupBatchWeightKg() { return new BigDecimal("300"); }

    @Override
    public String buildRoutingCode(Address o, Address d) {
        return "ARX-" + cityCode(o.getCity()) + "-" + cityCode(d.getCity());
    }

    /** Aramex simulator only collects inside Egypt's served cities. */
    @Override
    public boolean supportsPickupFrom(Address a) {
        return "EG".equals(norm(a.getCountry())) && PICKUP_CITIES.contains(norm(a.getCity()));
    }

    /** Aramex is zone-priced throughout; fast services get the express multiplier on top. */
    @Override
    public PricingStrategy selectPricingStrategy(CarrierService s, PricingContext c) {
        if (s.getEstimatedDeliveryDays() <= 1) return expressZone;
        return c.isInternational() ? zoneStrategy : weightStrategy;
    }
}
