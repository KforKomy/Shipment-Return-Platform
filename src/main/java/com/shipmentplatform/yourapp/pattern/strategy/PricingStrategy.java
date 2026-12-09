package com.shipmentplatform.yourapp.pattern.strategy;

/** Strategy interface: one algorithm for turning a CarrierService's rates into a price. */
public interface PricingStrategy {
    String name();
    PricingResult calculate(PricingContext context);
}
