package com.shipmentplatform.yourapp.shipment.service;

import com.shipmentplatform.yourapp.common.PagedResponse;
import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.common.exception.ResourceNotFoundException;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import com.shipmentplatform.yourapp.pattern.builder.ShipmentBuilder;
import com.shipmentplatform.yourapp.pattern.builder.ShipmentDirector;
import com.shipmentplatform.yourapp.pattern.composite.ConsolidatedShipment;
import com.shipmentplatform.yourapp.pattern.composite.ShipmentComponent;
import com.shipmentplatform.yourapp.shipment.dto.ConsolidateShipmentRequest;
import com.shipmentplatform.yourapp.shipment.dto.ConsolidateShipmentResponse;
import com.shipmentplatform.yourapp.shipment.dto.CreateShipmentRequest;
import com.shipmentplatform.yourapp.shipment.dto.CreateShipmentResponse;
import com.shipmentplatform.yourapp.shipment.dto.ShipmentDetailResponse;
import com.shipmentplatform.yourapp.shipment.dto.ShipmentSummaryResponse;
import com.shipmentplatform.yourapp.shipment.dto.ShippingLabelResponse;
import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import com.shipmentplatform.yourapp.shipment.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShipmentService {

    private static final BigDecimal DEFAULT_BASE_COST = new BigDecimal("15.00");
    private static final BigDecimal DEFAULT_PER_KG_RATE = new BigDecimal("2.50");
    private static final BigDecimal MIN_WEIGHT_COST = new BigDecimal("5.00");

    private final ShipmentRepository shipmentRepository;
    private final ShipmentDirector shipmentDirector;

    public CreateShipmentResponse createShipment(CreateShipmentRequest request) {
        BigDecimal baseCost = request.getBaseCost() != null
                ? request.getBaseCost()
                : DEFAULT_BASE_COST;

        BigDecimal weightCost = request.getWeightAndDistanceCost() != null
                ? request.getWeightAndDistanceCost()
                : estimateWeightCost(request.getParcels());

        Shipment shipment = shipmentDirector.constructSingleShipment(
                request.getQuoteId(),
                null,
                resolveCurrentUserEmail(),
                request.getSenderAddressId(),
                request.getRecipientAddressId(),
                request.getCarrierCode(),
                request.getServiceCode(),
                request.getOptionalServices(),
                request.getParcels(),
                baseCost,
                weightCost,
                request.getCurrency()
        );

        Shipment saved = shipmentRepository.save(shipment);
        return CreateShipmentResponse.builder()
                .shipmentId(saved.getShipmentId())
                .trackingNumber(saved.getTrackingNumber())
                .status(saved.getStatus())
                .totalWeightKg(saved.getTotalWeightKg())
                .totalCost(saved.getTotalCost())
                .isConsolidated(saved.isConsolidated())
                .build();
    }

    public ConsolidateShipmentResponse consolidateShipments(ConsolidateShipmentRequest request) {
        List<Shipment> childShipments = shipmentRepository.findByShipmentIdIn(request.getChildShipmentIds());

        Shipment master = shipmentDirector.constructConsolidatedShipment(
                request.getBundleName(),
                null,
                resolveCurrentUserEmail(),
                request.getSenderAddressId(),
                request.getDestinationHubAddressId(),
                request.getCarrierCode(),
                request.getServiceCode(),
                request.getChildShipmentIds(),
                childShipments,
                request.getOptionalServices(),
                ShipmentBuilder.DEFAULT_MAX_CONTAINER_WEIGHT_KG,
                null
        );

        Shipment saved = shipmentRepository.save(master);
        return ConsolidateShipmentResponse.builder()
                .masterShipmentId(saved.getShipmentId())
                .masterTrackingNumber(saved.getTrackingNumber())
                .isConsolidated(saved.isConsolidated())
                .childCount(saved.getChildShipmentIds().size())
                .aggregatedWeightKg(saved.getTotalWeightKg())
                .discountedBundleCost(saved.getTotalCost())
                .build();
    }

    private String resolveCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user.email();
        }
        return null;
    }

    public PagedResponse<ShipmentSummaryResponse> listShipments(
            ShipmentStatus status,
            String carrierCode,
            int page,
            int limit
    ) {
        int safePage = Math.max(0, page);
        int safeLimit = limit <= 0 ? 10 : Math.min(limit, 100);
        Pageable pageable = PageRequest.of(safePage, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"));

        boolean hasStatus = status != null;
        boolean hasCarrier = carrierCode != null && !carrierCode.isBlank();

        Page<Shipment> result;
        if (hasStatus && hasCarrier) {
            result = shipmentRepository.findByStatusAndCarrierCode(status, carrierCode, pageable);
        } else if (hasStatus) {
            result = shipmentRepository.findByStatus(status, pageable);
        } else if (hasCarrier) {
            result = shipmentRepository.findByCarrierCode(carrierCode, pageable);
        } else {
            result = shipmentRepository.findAll(pageable);
        }

        Page<ShipmentSummaryResponse> mapped = result.map(this::toSummary);
        return PagedResponse.from(mapped);
    }

    public ShipmentDetailResponse getShipmentDetails(Long shipmentId) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + shipmentId));

        List<Shipment> childShipments = List.of();
        if (shipment.isConsolidated()
                && shipment.getChildShipmentIds() != null
                && !shipment.getChildShipmentIds().isEmpty()) {
            childShipments = shipmentRepository.findByShipmentIdIn(shipment.getChildShipmentIds());
        }

        ConsolidatedShipment composite = ConsolidatedShipment.fromShipment(shipment, childShipments);

        return ShipmentDetailResponse.builder()
                .shipmentId(shipment.getShipmentId())
                .trackingNumber(shipment.getTrackingNumber())
                .quoteId(shipment.getQuoteId())
                .bundleName(shipment.getBundleName())
                .senderAddressId(shipment.getSenderAddressId())
                .recipientAddressId(shipment.getRecipientAddressId())
                .destinationHubAddressId(shipment.getDestinationHubAddressId())
                .carrierCode(shipment.getCarrierCode())
                .serviceCode(shipment.getServiceCode())
                .status(shipment.getStatus())
                .deliveredAt(shipment.getDeliveredAt())
                .containsHazmat(shipment.isContainsHazmat())
                .optionalServices(shipment.getOptionalServices())
                .totalDeclaredValue(shipment.getTotalDeclaredValue())
                .totalWeightKg(shipment.getTotalWeightKg())
                .isConsolidated(shipment.isConsolidated())
                .childShipmentIds(shipment.getChildShipmentIds())
                .parcels(shipment.getParcels())
                .costBreakdown(ShipmentDetailResponse.CostBreakdown.builder()
                        .baseCost(shipment.getBaseCost())
                        .weightAndDistanceCost(shipment.getWeightAndDistanceCost())
                        .optionalServicesCost(shipment.getOptionalServicesCost())
                        .totalCost(shipment.getTotalCost())
                        .currency(shipment.getCurrency())
                        .build())
                .compositeTree(toCompositeNode(composite))
                .createdAt(shipment.getCreatedAt())
                .updatedAt(shipment.getUpdatedAt())
                .build();
    }

    public ShippingLabelResponse generateLabel(Long shipmentId, String format) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + shipmentId));

        String normalizedFormat = (format == null || format.isBlank())
                ? "JSON"
                : format.trim().toUpperCase();

        String carrierPrefix = shipment.getCarrierCode().replace("_SIM", "").toUpperCase();
        String carrierFormat = carrierPrefix + "_4X6_THERMAL";
        String barcodeData = "|| ||| | |||| " + shipment.getShipmentId();
        String routingCode = "CAI-DXB-" + (shipment.getShipmentId() % 100);

        String rawContent = String.format(
                "{\"trackingNumber\":\"%s\",\"carrier\":\"%s\",\"service\":\"%s\",\"weightKg\":%s}",
                shipment.getTrackingNumber(),
                shipment.getCarrierCode(),
                shipment.getServiceCode(),
                shipment.getTotalWeightKg()
        );

        String labelPayload = switch (normalizedFormat) {
            case "JSON" -> rawContent;
            case "PDF_BASE64" -> Base64.getEncoder().encodeToString(rawContent.getBytes(StandardCharsets.UTF_8));
            case "ZPL" -> "^XA^FO50,50^ADN,36,20^FD" + shipment.getTrackingNumber() + "^FS^XZ";
            default -> throw new BadRequestException("Unsupported label format: " + format);
        };

        return ShippingLabelResponse.builder()
                .shipmentId(shipment.getShipmentId())
                .trackingNumber(shipment.getTrackingNumber())
                .carrierFormat(carrierFormat)
                .barcodeData(barcodeData)
                .routingCode(routingCode)
                .labelPayload(labelPayload)
                .build();
    }

    private BigDecimal estimateWeightCost(List<ParcelItem> parcels) {
        if (parcels == null || parcels.isEmpty()) {
            return MIN_WEIGHT_COST;
        }
        BigDecimal totalWeight = parcels.stream()
                .map(p -> {
                    BigDecimal w = p.getWeightKg() != null ? p.getWeightKg() : BigDecimal.ZERO;
                    return w.multiply(BigDecimal.valueOf(Math.max(1, p.getQuantity())));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal computed = totalWeight.multiply(DEFAULT_PER_KG_RATE).setScale(2, RoundingMode.HALF_UP);
        return computed.max(MIN_WEIGHT_COST);
    }

    private ShipmentSummaryResponse toSummary(Shipment shipment) {
        return ShipmentSummaryResponse.builder()
                .shipmentId(shipment.getShipmentId())
                .trackingNumber(shipment.getTrackingNumber())
                .bundleName(shipment.getBundleName())
                .carrierCode(shipment.getCarrierCode())
                .serviceCode(shipment.getServiceCode())
                .status(shipment.getStatus())
                .totalWeightKg(shipment.getTotalWeightKg())
                .totalCost(shipment.getTotalCost())
                .currency(shipment.getCurrency())
                .isConsolidated(shipment.isConsolidated())
                .createdAt(shipment.getCreatedAt())
                .build();
    }

    private ShipmentDetailResponse.CompositeNodeResponse toCompositeNode(ShipmentComponent component) {
        List<ShipmentDetailResponse.CompositeNodeResponse> childNodes = component.getChildren().stream()
                .map(this::toCompositeNode)
                .toList();

        return ShipmentDetailResponse.CompositeNodeResponse.builder()
                .name(component.getName())
                .composite(component.isComposite())
                .parcelCount(component.getParcelCount())
                .totalWeightKg(component.getTotalWeightKg())
                .totalDeclaredValue(component.getTotalDeclaredValue())
                .containsHazmat(component.containsHazmat())
                .children(childNodes)
                .build();
    }
}
