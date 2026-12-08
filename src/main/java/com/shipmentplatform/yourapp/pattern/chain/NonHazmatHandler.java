package com.shipmentplatform.yourapp.pattern.chain;

import com.shipmentplatform.yourapp.common.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class NonHazmatHandler extends EligibilityHandler {

    @Override
    public void handle(EligibilityContext context) {
        if (context.getShipment().isContainsHazmat()) {
            throw new BusinessRuleException(
                    "Shipment contains hazardous materials (HAZMAT) and is not eligible for standard return");
        }

        List<Long> shipmentItems = context.getShipment().getItemIds();
        List<Long> requestedItems = context.getRequestedItemIds();
        if (shipmentItems != null && !shipmentItems.isEmpty() && requestedItems != null) {
            boolean allValid = shipmentItems.containsAll(requestedItems);
            if (!allValid) {
                throw new BusinessRuleException(
                        "One or more requested itemIds do not belong to original shipment "
                                + context.getShipment().getShipmentId());
            }
        }

        context.addPassedCheck("NON_HAZMAT_CHECK");
        passToNext(context);
    }
}