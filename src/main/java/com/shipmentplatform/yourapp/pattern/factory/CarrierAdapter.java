package com.shipmentplatform.yourapp.pattern.factory;

import com.shipmentplatform.yourapp.address.model.Address;
import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import com.shipmentplatform.yourapp.pattern.strategy.PricingContext;
import com.shipmentplatform.yourapp.pattern.strategy.PricingStrategy;
import java.math.BigDecimal;

/**
 * Product interface of the factory. Everything carrier-specific lives behind it so that
 * no other layer contains "if (carrier == DHL)" logic.
 */
public interface CarrierAdapter {

    String getCarrierCode();

    /** Label layout, e.g. DHL_4X6_THERMAL (used by Anas for POST /shipments/{id}/label). */
    String getLabelFormat();

    /** Routing code printed on labels, e.g. CAI-DUB-04. */
    String buildRoutingCode(Address origin, Address destination);

    /** Pickup zone rule (used by Ziad when scheduling pickups). */
    boolean supportsPickupFrom(Address address);

    /** Vehicle capacity for a pickup batch (used by Ziad). */
    BigDecimal getMaxPickupBatchWeightKg();

    /** Chargeable weight = max(actual, volumetric) using this carrier's volumetric divisor. */
    BigDecimal chargeableWeightKg(BigDecimal weightKg, BigDecimal lengthCm, BigDecimal widthCm, BigDecimal heightCm);

    /** Picks the Strategy this carrier uses for the given service. */
    PricingStrategy selectPricingStrategy(CarrierService service, PricingContext context);
}
