package com.shipmentplatform.yourapp.pattern.builder;

import com.shipmentplatform.yourapp.common.SequenceGeneratorService;
import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.pattern.decorator.RateDecoratorService;
import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Director in the Builder pattern that orchestrates {@link ShipmentBuilder}
 * to construct single and consolidated shipments consistently.
 */
@Component
@RequiredArgsConstructor
public class ShipmentDirector {

    private static final BigDecimal BUNDLE_DISCOUNT_MULTIPLIER = new BigDecimal("0.90");

    private final SequenceGeneratorService sequenceGeneratorService;
    private final RateDecoratorService rateDecoratorService;

    public Shipment constructSingleShipment(
            String quoteId,
            Long merchantId,
            String createdBy,
            Long senderAddressId,
            Long recipientAddressId,
            String carrierCode,
            String serviceCode,
            List<String> optionalServices,
            List<ParcelItem> parcels,
            BigDecimal baseCost,
            BigDecimal weightAndDistanceCost,
            String currency
    ) {
        long id = sequenceGeneratorService.generateSequence(Shipment.SEQUENCE_NAME);

        return new ShipmentBuilder()
                .shipmentId(id)
                .quoteId(quoteId)
                .merchantId(merchantId)
                .createdBy(createdBy)
                .senderAddressId(senderAddressId)
                .recipientAddressId(recipientAddressId)
                .carrierCode(carrierCode)
                .serviceCode(serviceCode)
                .status(ShipmentStatus.LABEL_CREATED)
                .optionalServices(optionalServices)
                .parcels(parcels)
                .consolidated(false)
                .pricing(baseCost, weightAndDistanceCost, currency, rateDecoratorService)
                .build();
    }

    public Shipment constructConsolidatedShipment(
            String bundleName,
            Long merchantId,
            String createdBy,
            Long senderAddressId,
            Long destinationHubAddressId,
            String carrierCode,
            String serviceCode,
            List<Long> requestedChildIds,
            List<Shipment> resolvedChildShipments,
            List<String> optionalServices,
            BigDecimal maxContainerWeightKg,
            String currency
    ) {
        if (requestedChildIds == null || requestedChildIds.isEmpty()) {
            throw new BadRequestException("childShipmentIds must not be empty");
        }

        Set<Long> resolvedIds = resolvedChildShipments.stream()
                .map(Shipment::getShipmentId)
                .collect(Collectors.toSet());
        List<Long> missingIds = requestedChildIds.stream()
                .filter(id -> !resolvedIds.contains(id))
                .toList();
        if (!missingIds.isEmpty()) {
            throw new BadRequestException("Child shipment(s) not found: " + missingIds);
        }

        BigDecimal combinedBase = resolvedChildShipments.stream()
                .map(s -> s.getBaseCost() != null ? s.getBaseCost() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .multiply(BUNDLE_DISCOUNT_MULTIPLIER)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal combinedWeightCost = resolvedChildShipments.stream()
                .map(s -> s.getWeightAndDistanceCost() != null ? s.getWeightAndDistanceCost() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .multiply(BUNDLE_DISCOUNT_MULTIPLIER)
                .setScale(2, RoundingMode.HALF_UP);

        long id = sequenceGeneratorService.generateSequence(Shipment.SEQUENCE_NAME);

        return new ShipmentBuilder()
                .shipmentId(id)
                .bundleName(bundleName)
                .merchantId(merchantId)
                .createdBy(createdBy)
                .senderAddressId(senderAddressId)
                .destinationHubAddressId(destinationHubAddressId)
                .carrierCode(carrierCode)
                .serviceCode(serviceCode)
                .status(ShipmentStatus.LABEL_CREATED)
                .optionalServices(optionalServices)
                .childShipments(resolvedChildShipments)
                .consolidated(true)
                .maxContainerWeightKg(maxContainerWeightKg)
                .pricing(combinedBase, combinedWeightCost, currency, rateDecoratorService)
                .build();
    }
}
