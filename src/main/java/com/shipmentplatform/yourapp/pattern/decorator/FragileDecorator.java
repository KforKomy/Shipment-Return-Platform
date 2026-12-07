package com.shipmentplatform.yourapp.pattern.decorator;

import java.math.BigDecimal;

/**
 * Concrete Decorator adding fragile handling protection (2.50 EGP).
 */
public class FragileDecorator extends RateCalculatorDecorator {

    public static final String SERVICE_CODE = "FRAGILE_HANDLING";
    private static final BigDecimal FRAGILE_FEE = new BigDecimal("2.50");

    public FragileDecorator(RateCalculator wrapped) {
        super(wrapped);
    }

    @Override
    protected BigDecimal getAddonCost() {
        return FRAGILE_FEE;
    }

    @Override
    protected String getServiceCode() {
        return SERVICE_CODE;
    }
}