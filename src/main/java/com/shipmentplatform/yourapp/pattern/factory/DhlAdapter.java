package com.shipmentplatform.yourapp.pattern.factory;

import com.shipmentplatform.yourapp.address.model.Address;
import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import com.shipmentplatform.yourapp.pattern.strategy.*;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
public class DhlAdapter extends AbstractCarrierAdapter {

    public static final String CODE = "DHL_SIM";

    private final PricingStrategy expressDomestic;
    private final PricingStrategy expressInternational;

    public DhlAdapter(WeightPricingStrategy weight, ZoneDistanceStrategy zone) {
        super(weight, zone);
        this.expressDomestic = new ExpressSpeedStrategy(weight);
        this.expressInternational = new ExpressSpeedStrategy(zone);
    }

    @Override public String getCarrierCode() { return CODE; }
    @Override public String getLabelFormat() { return "DHL_4X6_THERMAL"; }
    @Override protected BigDecimal volumetricDivisor() { return new BigDecimal("5000"); }
    @Override public BigDecimal getMaxPickupBatchWeightKg() { return new BigDecimal("500"); }

    @Override
    public String buildRoutingCode(Address o, Address d) {
        String zone = norm(o.getCountry()).equals(norm(d.getCountry())) ? "01" : "04";
        return cityCode(o.getCity()) + "-" + cityCode(d.getCity()) + "-" + zone;
    }

    /** DHL picks up from any address that has a country. */
    @Override
    public boolean supportsPickupFrom(Address a) { return !norm(a.getCountry()).isEmpty(); }

    @Override
    public PricingStrategy selectPricingStrategy(CarrierService s, PricingContext c) {
        if (s.getEstimatedDeliveryDays() <= 1) {
            return c.isInternational() ? expressInternational : expressDomestic;
        }
        return c.isInternational() ? zoneStrategy : weightStrategy;
    }
}
