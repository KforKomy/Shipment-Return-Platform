package com.shipmentplatform.yourapp.returns.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.shipmentplatform.yourapp.returns.model.Claim;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimStatus;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClaimResponse {

    private Long claimId;
    private Long shipmentId;
    private ClaimType claimType;
    private BigDecimal claimedAmount;
    private String description;
    private ClaimStatus status;
    private boolean insuredCoverage;
    private BigDecimal maxPayoutEligible;
    private BigDecimal approvedPayoutAmount;
    private String adminNotes;
    private Instant createdAt;
    private Instant resolvedAt;

    public static ClaimResponse from(Claim claim) {
        return ClaimResponse.builder()
                .claimId(claim.getClaimId())
                .shipmentId(claim.getShipmentId())
                .claimType(claim.getClaimType())
                .claimedAmount(claim.getClaimedAmount())
                .description(claim.getDescription())
                .status(claim.getStatus())
                .insuredCoverage(claim.isInsuredCoverage())
                .maxPayoutEligible(claim.getMaxPayoutEligible())
                .approvedPayoutAmount(claim.getApprovedPayoutAmount())
                .adminNotes(claim.getAdminNotes())
                .createdAt(claim.getCreatedAt())
                .resolvedAt(claim.getResolvedAt())
                .build();
    }
}