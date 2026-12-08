package com.shipmentplatform.yourapp.pattern.decorator;

import java.math.BigDecimal;

/**
 * Concrete Decorator adding recipient signature-on-delivery (2.00 EGP).
 */
public class SignatureDecorator extends RateCalculatorDecorator {

    public static final String SERVICE_CODE = "SIGNATURE_REQUIRED";
    private static final BigDecimal SIGNATURE_FEE = new BigDecimal("2.00");

    public SignatureDecorator(RateCalculator wrapped) {
        super(wrapped);
    }

    @Override
    protected BigDecimal getAddonCost() {
        return SIGNATURE_FEE;
    }

    @Override
    protected String getServiceCode() {
        return SERVICE_CODE;
    }
}