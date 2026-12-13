package com.shipmentplatform.yourapp.pattern.chain;

import com.shipmentplatform.yourapp.shipment.integration.ShipmentInfo;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
public class EligibilityContext {

    public enum OperationType {
        RETURN,
        CLAIM
    }

    private final OperationType operationType;
    private final ShipmentInfo shipment;

    // Return-specific inputs
    private final List<Long> requestedItemIds;

    // Claim-specific inputs
    private final ClaimType claimType;
    private final BigDecimal claimedAmount;

    // Accumulated outputs populated as the request passes through the chain
    @Builder.Default
    private final List<String> passedChecks = new ArrayList<>();

    private boolean insuredCoverage;
    private BigDecimal maxPayoutEligible;

    public void addPassedCheck(String checkName) {
        this.passedChecks.add(checkName);
    }
}