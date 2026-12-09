package com.shipmentplatform.yourapp.pattern.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {
    private Money() {}
    public static BigDecimal of(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }
}
