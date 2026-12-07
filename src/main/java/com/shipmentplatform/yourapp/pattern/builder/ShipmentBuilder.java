package com.shipmentplatform.yourapp.pattern.builder;

import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.pattern.composite.ConsolidatedShipment;
import com.shipmentplatform.yourapp.pattern.composite.SingleParcel;
import com.shipmentplatform.yourapp.pattern.decorator.RateCalculator;
import com.shipmentplatform.yourapp.pattern.decorator.RateDecoratorService;
import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Builder for constructing validated single and consolidated {@link Shipment} aggregates.
 */
public class ShipmentBuilder {

    public static final BigDecimal DEFAULT_MAX_CONTAINER_WEIGHT_KG = new BigDecimal("500.00");

    private Long shipmentId;
    private String trackingNumber;
    private String quoteId;
    private String bundleName;
    private Long merchantId;
    private String createdBy;
    private Long senderAddressId;
    private Long recipientAddressId;
    private Long destinationHubAddressId;
    private String carrierCode;
    private String serviceCode;
    private ShipmentStatus status = ShipmentStatus.LABEL_CREATED;
    private List<String> optionalServices = new ArrayList<>();
    private List<ParcelItem> parcels = new ArrayList<>();
    private List<Shipment> childShipments = new ArrayList<>();
    private boolean consolidated;
    private BigDecimal baseCost = BigDecimal.ZERO;
    private BigDecimal weightAndDistanceCost = BigDecimal.ZERO;
    private String currency = "EGP";
    private BigDecimal maxContainerWeightKg = DEFAULT_MAX_CONTAINER_WEIGHT_KG;
    private RateDecoratorService rateDecoratorService;

    public ShipmentBuilder shipmentId(Long shipmentId) {
        this.shipmentId = shipmentId;
        return this;
    }

    public ShipmentBuilder trackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
        return this;
    }

    public ShipmentBuilder quoteId(String quoteId) {
        this.quoteId = quoteId;
        return this;
    }

    public ShipmentBuilder bundleName(String bundleName) {
        this.bundleName = bundleName;
        return this;
    }

    public ShipmentBuilder merchantId(Long merchantId) {
        this.merchantId = merchantId;
        return this;
    }

    public ShipmentBuilder createdBy(String createdBy) {
        this.createdBy = createdBy;
        return this;
    }

    public ShipmentBuilder senderAddressId(Long senderAddressId) {
        this.senderAddressId = senderAddressId;
        return this;
    }

    public ShipmentBuilder recipientAddressId(Long recipientAddressId) {
        this.recipientAddressId = recipientAddressId;
        return this;
    }

    public ShipmentBuilder destinationHubAddressId(Long destinationHubAddressId) {
        this.destinationHubAddressId = destinationHubAddressId;
        return this;
    }

    public ShipmentBuilder carrierCode(String carrierCode) {
        this.carrierCode = carrierCode;
        return this;
    }

    public ShipmentBuilder serviceCode(String serviceCode) {
        this.serviceCode = serviceCode;
        return this;
    }

    public ShipmentBuilder status(ShipmentStatus status) {
        if (status != null) {
            this.status = status;
        }
        return this;
    }

    public ShipmentBuilder optionalServices(List<String> optionalServices) {
        this.optionalServices = optionalServices != null ? new ArrayList<>(optionalServices) : new ArrayList<>();
        return this;
    }

    public ShipmentBuilder parcels(List<ParcelItem> parcels) {
        this.parcels = parcels != null ? new ArrayList<>(parcels) : new ArrayList<>();
        return this;
    }

    public ShipmentBuilder childShipments(List<Shipment> childShipments) {
        this.childShipments = childShipments != null ? new ArrayList<>(childShipments) : new ArrayList<>();
        return this;
    }

    public ShipmentBuilder consolidated(boolean consolidated) {
        this.consolidated = consolidated;
        return this;
    }

    public ShipmentBuilder pricing(
            BigDecimal baseCost,
            BigDecimal weightAndDistanceCost,
            String currency,
            RateDecoratorService rateDecoratorService
    ) {
        this.baseCost = baseCost != null ? baseCost : BigDecimal.ZERO;
        this.weightAndDistanceCost = weightAndDistanceCost != null ? weightAndDistanceCost : BigDecimal.ZERO;
        if (currency != null && !currency.isBlank()) {
            this.currency = currency;
        }
        this.rateDecoratorService = rateDecoratorService;
        return this;
    }

    public ShipmentBuilder maxContainerWeightKg(BigDecimal maxContainerWeightKg) {
        if (maxContainerWeightKg != null && maxContainerWeightKg.compareTo(BigDecimal.ZERO) > 0) {
            this.maxContainerWeightKg = maxContainerWeightKg;
        }
        return this;
    }

    public Shipment build() {
        validateCommonFields();

        ConsolidatedShipment composite = new ConsolidatedShipment(
                shipmentId,
                trackingNumber,
                bundleName,
                carrierCode,
                serviceCode
        );

        List<Long> childIds = new ArrayList<>();
        if (consolidated) {
            validateConsolidation(childIds, composite);
        } else {
            validateSingleShipment(composite);
        }

        BigDecimal totalWeightKg = composite.getTotalWeightKg();
        BigDecimal totalDeclaredValue = composite.getTotalDeclaredValue();
        boolean containsHazmat = composite.containsHazmat();

        if (consolidated && totalWeightKg.compareTo(maxContainerWeightKg) > 0) {
            throw new BadRequestException(
                    String.format("Consolidated weight %.2f kg exceeds container max weight limit of %.2f kg",
                            totalWeightKg, maxContainerWeightKg)
            );
        }

        BigDecimal resolvedOptionalCost = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal resolvedTotalCost = baseCost.add(weightAndDistanceCost).setScale(2, RoundingMode.HALF_UP);
        List<String> appliedServices = new ArrayList<>(optionalServices);
        String resolvedCurrency = currency;

        if (rateDecoratorService != null) {
            RateCalculator calculator = rateDecoratorService.applyOptionalServices(
                    baseCost,
                    weightAndDistanceCost,
                    optionalServices,
                    totalDeclaredValue
            );
            resolvedOptionalCost = calculator.getOptionalServicesCost();
            resolvedTotalCost = calculator.getTotalPrice();
            appliedServices = new ArrayList<>(calculator.getAppliedServices());
            if (currency == null || currency.isBlank()) {
                resolvedCurrency = calculator.getCurrency();
            }
        }

        String resolvedTracking = (trackingNumber != null && !trackingNumber.isBlank())
                ? trackingNumber
                : generateTrackingNumber();

        Instant now = Instant.now();
        return Shipment.builder()
                .shipmentId(shipmentId)
                .trackingNumber(resolvedTracking)
                .quoteId(quoteId)
                .bundleName(bundleName)
                .merchantId(merchantId)
                .createdBy(createdBy)
                .senderAddressId(senderAddressId)
                .recipientAddressId(recipientAddressId)
                .destinationHubAddressId(destinationHubAddressId)
                .carrierCode(carrierCode)
                .serviceCode(serviceCode)
                .status(status)
                .containsHazmat(containsHazmat)
                .optionalServices(appliedServices)
                .totalDeclaredValue(totalDeclaredValue)
                .totalWeightKg(totalWeightKg)
                .baseCost(baseCost.setScale(2, RoundingMode.HALF_UP))
                .weightAndDistanceCost(weightAndDistanceCost.setScale(2, RoundingMode.HALF_UP))
                .optionalServicesCost(resolvedOptionalCost)
                .totalCost(resolvedTotalCost)
                .currency(resolvedCurrency)
                .isConsolidated(consolidated)
                .childShipmentIds(childIds)
                .parcels(consolidated ? List.of() : new ArrayList<>(parcels))
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    private void validateCommonFields() {
        if (shipmentId == null) {
            throw new BadRequestException("Shipment ID must be assigned before building");
        }
        if (senderAddressId == null) {
            throw new BadRequestException("Sender address ID is required");
        }
        if (carrierCode == null || carrierCode.isBlank()) {
            throw new BadRequestException("Carrier code is required");
        }
        if (serviceCode == null || serviceCode.isBlank()) {
            throw new BadRequestException("Service code is required");
        }
    }

    private void validateSingleShipment(ConsolidatedShipment composite) {
        if (recipientAddressId == null) {
            throw new BadRequestException("Recipient address ID is required for a single shipment");
        }
        if (parcels == null || parcels.isEmpty()) {
            throw new BadRequestException("At least one parcel is required for a single shipment");
        }
        for (ParcelItem parcel : parcels) {
            composite.addComponent(new SingleParcel(parcel));
        }
    }

    private void validateConsolidation(List<Long> childIds, ConsolidatedShipment composite) {
        if (destinationHubAddressId == null) {
            throw new BadRequestException("Destination hub address ID is required for consolidation");
        }
        if (childShipments == null || childShipments.isEmpty()) {
            throw new BadRequestException("At least one child shipment is required for consolidation");
        }

        for (Shipment child : childShipments) {
            if (child.isConsolidated()) {
                throw new BadRequestException(
                        "Child shipment " + child.getShipmentId() + " is already a consolidated bundle"
                );
            }
            if (!Objects.equals(carrierCode, child.getCarrierCode())) {
                throw new BadRequestException(String.format(
                        "Child shipment %d carrier '%s' does not match bundle carrier '%s'",
                        child.getShipmentId(), child.getCarrierCode(), carrierCode
                ));
            }
            if (!Objects.equals(serviceCode, child.getServiceCode())) {
                throw new BadRequestException(String.format(
                        "Child shipment %d service '%s' does not match bundle service '%s'",
                        child.getShipmentId(), child.getServiceCode(), serviceCode
                ));
            }
            childIds.add(child.getShipmentId());
            composite.addComponent(ConsolidatedShipment.fromShipment(child, List.of()));
        }
    }

    private String generateTrackingNumber() {
        if (consolidated) {
            return "TRK-BUNDLE-" + shipmentId;
        }
        String prefix = carrierCode.replace("_SIM", "").toUpperCase();
        return "TRK-" + prefix + "-" + shipmentId;
    }
}
