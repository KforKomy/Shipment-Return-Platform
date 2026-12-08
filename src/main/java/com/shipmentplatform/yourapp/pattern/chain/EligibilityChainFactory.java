package com.shipmentplatform.yourapp.pattern.chain;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EligibilityChainFactory {

    public EligibilityHandler buildReturnEligibilityChain() {
        EligibilityHandler deliveredCheck = new DeliveredStatusHandler();
        EligibilityHandler returnWindowCheck = new ReturnWindowHandler();
        EligibilityHandler nonHazmatCheck = new NonHazmatHandler();

        deliveredCheck
                .setNext(returnWindowCheck)
                .setNext(nonHazmatCheck);

        return deliveredCheck;
    }

    public EligibilityHandler buildClaimEligibilityChain() {
        EligibilityHandler deliveredCheck = new DeliveredStatusHandler();
        EligibilityHandler insuranceCheck = new InsuranceCoverageHandler();

        deliveredCheck.setNext(insuranceCheck);

        return deliveredCheck;
    }
}