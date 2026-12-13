package com.shipmentplatform.yourapp.returns.service;

import com.shipmentplatform.yourapp.common.dto.PagedResponse;
import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.common.exception.BusinessRuleException;
import com.shipmentplatform.yourapp.common.exception.ConflictException;
import com.shipmentplatform.yourapp.common.exception.ResourceNotFoundException;
import com.shipmentplatform.yourapp.common.sequence.SequenceGeneratorService;
import com.shipmentplatform.yourapp.returns.dto.CreateClaimRequest;
import com.shipmentplatform.yourapp.returns.dto.ResolveClaimRequest;
import com.shipmentplatform.yourapp.returns.dto.ClaimResponse;
import com.shipmentplatform.yourapp.shipment.integration.ShipmentGateway;
import com.shipmentplatform.yourapp.shipment.integration.ShipmentInfo;
import com.shipmentplatform.yourapp.returns.model.Claim;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimStatus;
import com.shipmentplatform.yourapp.pattern.chain.EligibilityChainFactory;
import com.shipmentplatform.yourapp.pattern.chain.EligibilityContext;
import com.shipmentplatform.yourapp.pattern.chain.EligibilityHandler;
import com.shipmentplatform.yourapp.returns.repository.ClaimRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final ShipmentGateway shipmentGateway;
    private final EligibilityChainFactory chainFactory;

    public ClaimResponse submitClaim(CreateClaimRequest request, Long userId) {
        ShipmentGateway.ShipmentDetails details = shipmentGateway.findById(request.getShipmentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shipment not found with id: " + request.getShipmentId()));
        ShipmentInfo shipment = ShipmentInfo.from(details);

        EligibilityContext context = EligibilityContext.builder()
                .operationType(EligibilityContext.OperationType.CLAIM)
                .shipment(shipment)
                .claimType(request.getClaimType())
                .claimedAmount(request.getClaimedAmount())
                .build();

        // Execute Chain of Responsibility to validate status & evaluate insurance coverage
        EligibilityHandler chain = chainFactory.buildClaimEligibilityChain();
        chain.handle(context);

        Claim claim = Claim.builder()
                .claimId(sequenceGeneratorService.generateSequence(Claim.SEQUENCE_NAME))
                .shipmentId(request.getShipmentId())
                .filedByUserId(userId)
                .merchantId(shipment.getMerchantId())
                .claimType(request.getClaimType())
                .claimedAmount(request.getClaimedAmount())
                .description(request.getDescription())
                .status(ClaimStatus.UNDER_REVIEW)
                .insuredCoverage(context.isInsuredCoverage())
                .maxPayoutEligible(context.getMaxPayoutEligible())
                .createdAt(Instant.now())
                .build();

        Claim saved = claimRepository.save(claim);
        return ClaimResponse.from(saved);
    }

    public PagedResponse<ClaimResponse> listClaims(Long userId, String role, int page, int limit) {
        Pageable pageable = PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Claim> claimPage;
        if ("ADMIN".equalsIgnoreCase(role)) {
            claimPage = claimRepository.findAll(pageable);
        } else if ("MERCHANT".equalsIgnoreCase(role)) {
            claimPage = claimRepository.findByMerchantId(userId, pageable);
        } else {
            claimPage = claimRepository.findByFiledByUserId(userId, pageable);
        }

        return PagedResponse.<ClaimResponse>builder()
                .items(claimPage.getContent().stream().map(ClaimResponse::from).toList())
                .page(claimPage.getNumber())
                .limit(claimPage.getSize())
                .totalElements(claimPage.getTotalElements())
                .totalPages(claimPage.getTotalPages())
                .build();
    }

    public ClaimResponse resolveClaim(Long claimId, ResolveClaimRequest request) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + claimId));

        if (claim.getStatus() != ClaimStatus.UNDER_REVIEW) {
            throw new ConflictException("Claim " + claimId + " has already been resolved (" + claim.getStatus() + ")");
        }

        if (request.getResolution() == ClaimStatus.UNDER_REVIEW) {
            throw new BadRequestException("Resolution must be APPROVED or REJECTED");
        }

        if (request.getResolution() == ClaimStatus.APPROVED
                && request.getApprovedPayoutAmount().compareTo(claim.getMaxPayoutEligible()) > 0) {
            throw new BusinessRuleException(
                    "Approved payout (" + request.getApprovedPayoutAmount()
                            + ") exceeds max eligible payout (" + claim.getMaxPayoutEligible() + ")");
        }

        if (request.getResolution() == ClaimStatus.REJECTED
                && request.getApprovedPayoutAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("Rejected claims must have an approvedPayoutAmount of 0.00");
        }

        claim.setStatus(request.getResolution());
        claim.setApprovedPayoutAmount(request.getApprovedPayoutAmount());
        claim.setAdminNotes(request.getAdminNotes());
        claim.setResolvedAt(Instant.now());

        Claim saved = claimRepository.save(claim);
        return ClaimResponse.from(saved);
    }
}