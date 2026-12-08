package com.shipmentplatform.yourapp.pattern.decorator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Abstract Decorator that wraps another RateCalculator and delegates
 * base pricing while allowing subclasses to add optional service fees.
 */
public abstract class RateCalculatorDecorator implements RateCalculator {

    protected final RateCalculator wrapped;

    protected RateCalculatorDecorator(RateCalculator wrapped) {
        this.wrapped = Objects.requireNonNull(wrapped, "Wrapped RateCalculator must not be null");
    }

    protected abstract BigDecimal getAddonCost();

    protected abstract String getServiceCode();

    @Override
    public BigDecimal getBaseCost() {
        return wrapped.getBaseCost();
    }

    @Override
    public BigDecimal getWeightAndDistanceCost() {
        return wrapped.getWeightAndDistanceCost();
    }

    @Override
    public BigDecimal getOptionalServicesCost() {
        return wrapped.getOptionalServicesCost()
                .add(getAddonCost())
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal getTotalPrice() {
        return wrapped.getTotalPrice()
                .add(getAddonCost())
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String getCurrency() {
        return wrapped.getCurrency();
    }

    @Override
    public List<String> getAppliedServices() {
        List<String> services = new ArrayList<>(wrapped.getAppliedServices());
        services.add(getServiceCode());
        return Collections.unmodifiableList(services);
    }
}