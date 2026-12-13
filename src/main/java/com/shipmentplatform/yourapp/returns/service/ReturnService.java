package com.shipmentplatform.yourapp.returns.service;

import com.shipmentplatform.yourapp.common.dto.PagedResponse;
import com.shipmentplatform.yourapp.common.exception.ConflictException;
import com.shipmentplatform.yourapp.common.exception.ResourceNotFoundException;
import com.shipmentplatform.yourapp.common.sequence.SequenceGeneratorService;
import com.shipmentplatform.yourapp.returns.dto.CreateReturnRequest;
import com.shipmentplatform.yourapp.returns.dto.ReturnResponse;
import com.shipmentplatform.yourapp.shipment.integration.ShipmentGateway;
import com.shipmentplatform.yourapp.shipment.integration.ShipmentInfo;
import com.shipmentplatform.yourapp.returns.model.ReturnRequest;
import com.shipmentplatform.yourapp.returns.model.enums.ReturnStatus;
import com.shipmentplatform.yourapp.pattern.chain.EligibilityChainFactory;
import com.shipmentplatform.yourapp.pattern.chain.EligibilityContext;
import com.shipmentplatform.yourapp.pattern.chain.EligibilityHandler;
import com.shipmentplatform.yourapp.returns.repository.ReturnRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.Year;

@Service
@RequiredArgsConstructor
public class ReturnService {

    private final ReturnRequestRepository returnRequestRepository;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final ShipmentGateway shipmentGateway;
    private final EligibilityChainFactory chainFactory;

    public ReturnResponse createReturn(CreateReturnRequest request, Long userId) {
        if (returnRequestRepository.existsByOriginalShipmentIdAndStatus(
                request.getOriginalShipmentId(), ReturnStatus.APPROVED)) {
            throw new ConflictException(
                    "An approved return already exists for shipment " + request.getOriginalShipmentId());
        }

        ShipmentGateway.ShipmentDetails details = shipmentGateway.findById(request.getOriginalShipmentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shipment not found with id: " + request.getOriginalShipmentId()));
        ShipmentInfo shipment = ShipmentInfo.from(details);

        EligibilityContext context = EligibilityContext.builder()
                .operationType(EligibilityContext.OperationType.RETURN)
                .shipment(shipment)
                .requestedItemIds(request.getItemIds())
                .build();

        // Execute Chain of Responsibility (throws BusinessRuleException -> 422 if any check fails)
        EligibilityHandler chain = chainFactory.buildReturnEligibilityChain();
        chain.handle(context);

        long returnId = sequenceGeneratorService.generateSequence(ReturnRequest.SEQUENCE_NAME);
        String rmaNumber = "RMA-" + Year.now().getValue() + "-" + returnId;
        String returnTrackingNumber = "TRK-RET-" + (77000 + returnId);

        ReturnRequest entity = ReturnRequest.builder()
                .returnId(returnId)
                .rmaNumber(rmaNumber)
                .originalShipmentId(request.getOriginalShipmentId())
                .requestedByUserId(userId)
                .merchantId(shipment.getMerchantId())
                .reason(request.getReason())
                .comments(request.getComments())
                .itemIds(request.getItemIds())
                .status(ReturnStatus.APPROVED)
                .returnTrackingNumber(returnTrackingNumber)
                .eligibilityChecksPassed(context.getPassedChecks())
                .createdAt(Instant.now())
                .build();

        ReturnRequest saved = returnRequestRepository.save(entity);
        return ReturnResponse.from(saved);
    }

    public PagedResponse<ReturnResponse> listReturns(Long userId, String role, int page, int limit) {
        Pageable pageable = PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<ReturnRequest> returnPage;
        if ("ADMIN".equalsIgnoreCase(role) || "DISPATCHER".equalsIgnoreCase(role)) {
            returnPage = returnRequestRepository.findAll(pageable);
        } else if ("MERCHANT".equalsIgnoreCase(role)) {
            returnPage = returnRequestRepository.findByMerchantId(userId, pageable);
        } else {
            returnPage = returnRequestRepository.findByRequestedByUserId(userId, pageable);
        }

        return PagedResponse.<ReturnResponse>builder()
                .items(returnPage.getContent().stream().map(ReturnResponse::from).toList())
                .page(returnPage.getNumber())
                .limit(returnPage.getSize())
                .totalElements(returnPage.getTotalElements())
                .totalPages(returnPage.getTotalPages())
                .build();
    }
}