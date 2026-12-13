package com.shipmentplatform.yourapp.pattern.strategy;

import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import java.math.BigDecimal;

/** Everything a PricingStrategy may need, so strategies stay stateless and interchangeable. */
public record PricingContext(CarrierService service,
                             BigDecimal chargeableWeightKg,
                             BigDecimal distanceKm,
                             boolean sameCity,
                             boolean sameCountry) {

    public boolean isInternational() { return !sameCountry; }
}
