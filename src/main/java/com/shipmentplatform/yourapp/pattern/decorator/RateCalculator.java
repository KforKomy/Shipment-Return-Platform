package com.shipmentplatform.yourapp.pattern.decorator;

import java.math.BigDecimal;
import java.util.List;

/**
 * Component interface for the Decorator pattern.
 * Represents a shipping rate calculation that can be wrapped with optional add-on services.
 */
public interface RateCalculator {

    BigDecimal getBaseCost();

    BigDecimal getWeightAndDistanceCost();

    BigDecimal getOptionalServicesCost();

    BigDecimal getTotalPrice();

    String getCurrency();

    List<String> getAppliedServices();
}