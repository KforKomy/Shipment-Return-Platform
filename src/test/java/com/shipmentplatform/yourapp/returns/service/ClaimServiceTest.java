package com.shipmentplatform.yourapp.returns.service;

import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.common.exception.BusinessRuleException;
import com.shipmentplatform.yourapp.common.exception.ConflictException;
import com.shipmentplatform.yourapp.common.exception.ResourceNotFoundException;
import com.shipmentplatform.yourapp.common.sequence.SequenceGeneratorService;
import com.shipmentplatform.yourapp.returns.dto.CreateClaimRequest;
import com.shipmentplatform.yourapp.returns.dto.ResolveClaimRequest;
import com.shipmentplatform.yourapp.returns.dto.ClaimResponse;
import com.shipmentplatform.yourapp.shipment.integration.ShipmentGateway;
import com.shipmentplatform.yourapp.returns.model.Claim;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimStatus;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimType;
import com.shipmentplatform.yourapp.pattern.chain.EligibilityChainFactory;
import com.shipmentplatform.yourapp.returns.repository.ClaimRepository;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
    void submitClaim_shouldFetchShipmentDetailsAndEvaluateEligibility() {
        ShipmentGateway.ShipmentDetails details = new ShipmentGateway.ShipmentDetails(
                5001L,
                "TRK-DHL-5001",
                101L,
                "DHL_SIM",
                "EXPRESS_NEXT_DAY",
                ShipmentStatus.DELIVERED,
                Instant.now(),
                false,
                List.of("INSURANCE"),
                new BigDecimal("120.00"),
                new BigDecimal("2.50")
        );

        when(shipmentGateway.findById(5001L)).thenReturn(Optional.of(details));
        when(sequenceGeneratorService.generateSequence(Claim.SEQUENCE_NAME)).thenReturn(401L);
        when(claimRepository.save(any(Claim.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateClaimRequest request = CreateClaimRequest.builder()
                .shipmentId(5001L)
                .claimType(ClaimType.DAMAGED)
                .claimedAmount(new BigDecimal("100.00"))
                .description("Damaged box on arrival")
                .build();

        ClaimResponse response = claimService.submitClaim(request, 202L);

        assertThat(response.getClaimId()).isEqualTo(401L);
        assertThat(response.getShipmentId()).isEqualTo(5001L);
        assertThat(response.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
        assertThat(response.isInsuredCoverage()).isTrue();
        assertThat(response.getMaxPayoutEligible()).isEqualByComparingTo("120.00");
    }

    @Test
    void submitClaim_shouldThrowNotFoundWhenShipmentMissing() {
        when(shipmentGateway.findById(9999L)).thenReturn(Optional.empty());

        CreateClaimRequest request = CreateClaimRequest.builder()
                .shipmentId(9999L)
                .claimType(ClaimType.DAMAGED)
                .claimedAmount(new BigDecimal("50.00"))
                .description("Missing shipment")
                .build();

        assertThatThrownBy(() -> claimService.submitClaim(request, 202L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("9999");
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