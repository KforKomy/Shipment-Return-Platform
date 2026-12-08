package com.shipmentplatform.yourapp.service;

import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.common.exception.BusinessRuleException;
import com.shipmentplatform.yourapp.common.exception.ConflictException;
import com.shipmentplatform.yourapp.common.sequence.SequenceGeneratorService;
import com.shipmentplatform.yourapp.dto.request.ResolveClaimRequest;
import com.shipmentplatform.yourapp.dto.response.ClaimResponse;
import com.shipmentplatform.yourapp.integration.ShipmentGateway;
import com.shipmentplatform.yourapp.model.Claim;
import com.shipmentplatform.yourapp.model.enums.ClaimStatus;
import com.shipmentplatform.yourapp.model.enums.ClaimType;
import com.shipmentplatform.yourapp.pattern.chain.EligibilityChainFactory;
import com.shipmentplatform.yourapp.repository.ClaimRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

    @Mock
    private ClaimRepository claimRepository;

    @Mock
    private SequenceGeneratorService sequenceGeneratorService;

    @Mock
    private ShipmentGateway shipmentGateway;

    private ClaimService claimService;

    @BeforeEach
    void setUp() {
        claimService = new ClaimService(
                claimRepository,
                sequenceGeneratorService,
                shipmentGateway,
                new EligibilityChainFactory()
        );
    }

    @Test
    void resolveClaim_shouldApproveValidPayoutWithinCap() {
        Claim existing = Claim.builder()
                .claimId(401L)
                .shipmentId(5001L)
                .claimType(ClaimType.DAMAGED)
                .claimedAmount(new BigDecimal("120.00"))
                .maxPayoutEligible(new BigDecimal("120.00"))
                .insuredCoverage(true)
                .status(ClaimStatus.UNDER_REVIEW)
                .build();

        when(claimRepository.findById(401L)).thenReturn(Optional.of(existing));
        when(claimRepository.save(any(Claim.class))).thenAnswer(inv -> inv.getArgument(0));

        ResolveClaimRequest request = ResolveClaimRequest.builder()
                .resolution(ClaimStatus.APPROVED)
                .approvedPayoutAmount(new BigDecimal("120.00"))
                .adminNotes("Verified carrier damage report")
                .build();

        ClaimResponse response = claimService.resolveClaim(401L, request);

        assertThat(response.getStatus()).isEqualTo(ClaimStatus.APPROVED);
        assertThat(response.getApprovedPayoutAmount()).isEqualByComparingTo("120.00");
        assertThat(response.getResolvedAt()).isNotNull();
    }

    @Test
    void resolveClaim_shouldRejectApprovalExceedingMaxEligiblePayout() {
        Claim existing = Claim.builder()
                .claimId(401L)
                .status(ClaimStatus.UNDER_REVIEW)
                .maxPayoutEligible(new BigDecimal("25.00"))
                .build();

        when(claimRepository.findById(401L)).thenReturn(Optional.of(existing));

        ResolveClaimRequest request = ResolveClaimRequest.builder()
                .resolution(ClaimStatus.APPROVED)
                .approvedPayoutAmount(new BigDecimal("100.00"))
                .adminNotes("Attempt over cap")
                .build();

        assertThatThrownBy(() -> claimService.resolveClaim(401L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("exceeds max eligible payout");
    }

    @Test
    void resolveClaim_shouldRejectNonZeroPayoutOnRejectedClaim() {
        Claim existing = Claim.builder()
                .claimId(401L)
                .status(ClaimStatus.UNDER_REVIEW)
                .maxPayoutEligible(new BigDecimal("120.00"))
                .build();

        when(claimRepository.findById(401L)).thenReturn(Optional.of(existing));

        ResolveClaimRequest request = ResolveClaimRequest.builder()
                .resolution(ClaimStatus.REJECTED)
                .approvedPayoutAmount(new BigDecimal("50.00"))
                .adminNotes("Insufficient proof")
                .build();

        assertThatThrownBy(() -> claimService.resolveClaim(401L, request))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void resolveClaim_shouldThrowConflictWhenAlreadyResolved() {
        Claim existing = Claim.builder()
                .claimId(401L)
                .status(ClaimStatus.APPROVED)
                .build();

        when(claimRepository.findById(401L)).thenReturn(Optional.of(existing));

        ResolveClaimRequest request = ResolveClaimRequest.builder()
                .resolution(ClaimStatus.REJECTED)
                .approvedPayoutAmount(BigDecimal.ZERO)
                .adminNotes("Cannot re-resolve")
                .build();

        assertThatThrownBy(() -> claimService.resolveClaim(401L, request))
                .isInstanceOf(ConflictException.class);
    }
}