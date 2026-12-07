package com.shipmentplatform.yourapp.pattern.chain;

import com.shipmentplatform.yourapp.common.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class ReturnWindowHandler extends EligibilityHandler {

    private static final long MAX_RETURN_DAYS = 14L;

    @Override
    public void handle(EligibilityContext context) {
        Instant deliveredAt = context.getShipment().getDeliveredAt();
        if (deliveredAt == null) {
            throw new BusinessRuleException("Delivery timestamp is missing; cannot verify return window");
        }

        long daysSinceDelivery = ChronoUnit.DAYS.between(deliveredAt, Instant.now());
        if (daysSinceDelivery > MAX_RETURN_DAYS) {
            throw new BusinessRuleException(
                    "Return window of " + MAX_RETURN_DAYS + " days has expired (delivered "
                            + daysSinceDelivery + " days ago)");
        }

        context.addPassedCheck("RETURN_WINDOW_14_DAYS");
        passToNext(context);
    }
}