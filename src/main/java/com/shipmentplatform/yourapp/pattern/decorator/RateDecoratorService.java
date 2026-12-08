package com.shipmentplatform.yourapp.pattern.decorator;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Helper service that dynamically wraps a BaseRateCalculator with the
 * requested optional service decorators.
 */
@Service
public class RateDecoratorService {

    public RateCalculator applyOptionalServices(
            BigDecimal baseCost,
            BigDecimal weightAndDistanceCost,
            List<String> optionalServices
    ) {
        return applyOptionalServices(baseCost, weightAndDistanceCost, optionalServices, BigDecimal.ZERO);
    }

    public RateCalculator applyOptionalServices(
            BigDecimal baseCost,
            BigDecimal weightAndDistanceCost,
            List<String> optionalServices,
            BigDecimal declaredValue
    ) {
        RateCalculator calculator = new BaseRateCalculator(baseCost, weightAndDistanceCost);

        if (optionalServices == null || optionalServices.isEmpty()) {
            return calculator;
        }

        // Deduplicate while keeping order so a service isn't charged twice
        Set<String> uniqueServices = new LinkedHashSet<>();
        for (String service : optionalServices) {
            if (service != null && !service.isBlank()) {
                uniqueServices.add(service.trim().toUpperCase());
            }
        }

        for (String service : uniqueServices) {
            calculator = switch (service) {
                case InsuranceDecorator.SERVICE_CODE -> new InsuranceDecorator(calculator, declaredValue);
                case FragileDecorator.SERVICE_CODE -> new FragileDecorator(calculator);
                case SignatureDecorator.SERVICE_CODE -> new SignatureDecorator(calculator);
                default -> throw new IllegalArgumentException("Unsupported optional service: " + service);
            };
        }

        return calculator;
    }
}