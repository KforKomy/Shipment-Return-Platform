package com.shipmentplatform.yourapp.pattern.chain;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class InsuranceCoverageHandler extends EligibilityHandler {

    private static final BigDecimal UNINSURED_STANDARD_LIABILITY_CAP = new BigDecimal("25.00");

    @Override
    public void handle(EligibilityContext context) {
        List<String> optionalServices = context.getShipment().getOptionalServices();
        boolean hasInsurance = optionalServices != null && optionalServices.stream()
                .anyMatch(service -> "INSURANCE".equalsIgnoreCase(service));

        context.setInsuredCoverage(hasInsurance);

        if (hasInsurance) {
            BigDecimal declaredValue = context.getShipment().getTotalDeclaredValue();
            BigDecimal maxEligible = (declaredValue != null && declaredValue.compareTo(BigDecimal.ZERO) > 0)
                    ? declaredValue
                    : context.getClaimedAmount();
            context.setMaxPayoutEligible(maxEligible);
        } else {
            context.setMaxPayoutEligible(UNINSURED_STANDARD_LIABILITY_CAP);
        }

        context.addPassedCheck("INSURANCE_COVERAGE_EVALUATED");
        passToNext(context);
    }
}