package com.shipmentplatform.yourapp.pattern.chain;

import com.shipmentplatform.yourapp.common.exception.BusinessRuleException;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimType;
import org.springframework.stereotype.Component;

@Component
public class DeliveredStatusHandler extends EligibilityHandler {

    @Override
    public void handle(EligibilityContext context) {
        String status = context.getShipment().getStatus();

        // A LOST shipment claim can be filed while still in transit / exception (not delivered)
        if (context.getOperationType() == EligibilityContext.OperationType.CLAIM
                && context.getClaimType() == ClaimType.LOST) {
            if ("CREATED".equalsIgnoreCase(status)) {
                throw new BusinessRuleException(
                        "Cannot file a LOST claim for a shipment that has not been dispatched yet");
            }
            context.addPassedCheck("LOST_SHIPMENT_DISPATCH_CHECK");
            passToNext(context);
            return;
        }

        if (!"DELIVERED".equalsIgnoreCase(status)) {
            throw new BusinessRuleException(
                    "Shipment " + context.getShipment().getTrackingNumber()
                            + " must be DELIVERED (current status: " + status + ")");
        }

        context.addPassedCheck("DELIVERED_STATUS_CHECK");
        passToNext(context);
    }
}