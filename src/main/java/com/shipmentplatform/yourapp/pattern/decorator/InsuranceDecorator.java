package com.shipmentplatform.yourapp.pattern.decorator;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Concrete Decorator adding parcel insurance coverage.
 * Charges 2% of declared value with a minimum fee of 3.00 EGP.
 */
public class InsuranceDecorator extends RateCalculatorDecorator {

    public static final String SERVICE_CODE = "INSURANCE";
    private static final BigDecimal MIN_FEE = new BigDecimal("3.00");
    private static final BigDecimal COVERAGE_RATE = new BigDecimal("0.02");

    private final BigDecimal insuranceFee;

    public InsuranceDecorator(RateCalculator wrapped) {
        this(wrapped, BigDecimal.ZERO);
    }

    public InsuranceDecorator(RateCalculator wrapped, BigDecimal declaredValue) {
        super(wrapped);
        if (declaredValue == null || declaredValue.compareTo(BigDecimal.ZERO) <= 0) {
            this.insuranceFee = MIN_FEE;
        } else {
            BigDecimal percentageFee = declaredValue.multiply(COVERAGE_RATE)
                    .setScale(2, RoundingMode.HALF_UP);
            this.insuranceFee = percentageFee.max(MIN_FEE);
        }
    }

    @Override
    protected BigDecimal getAddonCost() {
        return insuranceFee;
    }

    @Override
    protected String getServiceCode() {
        return SERVICE_CODE;
    }
}