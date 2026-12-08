package com.shipmentplatform.yourapp.pattern.builder;

import com.shipmentplatform.yourapp.exception.BadRequestException;
import com.shipmentplatform.yourapp.exception.UnprocessableEntityException;
import com.shipmentplatform.yourapp.model.Address;
import com.shipmentplatform.yourapp.model.CarrierService;
import com.shipmentplatform.yourapp.model.Parcel;
import com.shipmentplatform.yourapp.model.Shipment;
import com.shipmentplatform.yourapp.model.ShipmentStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * GoF Builder Pattern (ConcreteBuilder): Validates addresses, parcel weights,
 * and carrier service limits while assembling a Shipment step-by-step.
 */
public class StandardShipmentBuilder implements ShipmentBuilder {

    private String userId;
    private Address senderAddress;
    private Address recipientAddress;
    private CarrierService carrierService;
    private final List<Parcel> parcels = new ArrayList<>();
    private boolean consolidated;
    private BigDecimal totalWeightKg;
    private BigDecimal totalCost;
    private Instant estimatedDeliveryAt;
    private boolean totalsCalculated;

    @Override
    public ShipmentBuilder reset(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new BadRequestException("User ID is required to build a shipment");
        }
        this.userId = userId;
        this.senderAddress = null;
        this.recipientAddress = null;
        this.carrierService = null;
        this.parcels.clear();
        this.consolidated = false;
        this.totalWeightKg = null;
        this.totalCost = null;
        this.estimatedDeliveryAt = null;
        this.totalsCalculated = false;
        return this;
    }

    @Override
    public ShipmentBuilder withSenderAddress(Address senderAddress) {
        if (senderAddress == null) {
            throw new BadRequestException("Sender address is required");
        }
        this.senderAddress = senderAddress;
        return this;
    }

    @Override
    public ShipmentBuilder withRecipientAddress(Address recipientAddress) {
        if (recipientAddress == null) {
            throw new BadRequestException("Recipient address is required");
        }
        this.recipientAddress = recipientAddress;
        return this;
    }

    @Override
    public ShipmentBuilder withCarrierService(CarrierService carrierService) {
        if (carrierService == null) {
            throw new BadRequestException("Carrier service is required");
        }
        if (!carrierService.isActive()) {
            throw new UnprocessableEntityException("Carrier service is not active: " + carrierService.getCarrierCode());
        }
        this.carrierService = carrierService;
        return this;
    }

    @Override
    public ShipmentBuilder addParcel(Parcel parcel) {
        if (parcel == null) {
            throw new BadRequestException("Parcel cannot be null");
        }
        if (parcel.getWeightKg() == null || parcel.getWeightKg().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Parcel weight must be greater than zero");
        }
        this.parcels.add(parcel);
        this.totalsCalculated = false;
        return this;
    }

    @Override
    public ShipmentBuilder addParcels(List<Parcel> parcels) {
        if (parcels == null || parcels.isEmpty()) {
            throw new BadRequestException("At least one parcel is required");
        }
        for (Parcel parcel : parcels) {
            addParcel(parcel);
        }
        return this;
    }

    @Override
    public ShipmentBuilder consolidated(boolean consolidated) {
        this.consolidated = consolidated;
        return this;
    }

    @Override
    public ShipmentBuilder calculateTotals() {
        validateReadyForCalculation();

        BigDecimal computedWeight = parcels.stream()
                .map(Parcel::getWeightKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (carrierService.getMaxWeightKg() != null
                && computedWeight.compareTo(carrierService.getMaxWeightKg()) > 0) {
            throw new UnprocessableEntityException(
                    "Total shipment weight " + computedWeight + " kg exceeds carrier limit of "
                            + carrierService.getMaxWeightKg() + " kg for " + carrierService.getCarrierCode()
            );
        }

        BigDecimal baseRate = carrierService.getBaseRate() != null ? carrierService.getBaseRate() : BigDecimal.ZERO;
        BigDecimal perKgRate = carrierService.getPerKgRate() != null ? carrierService.getPerKgRate() : BigDecimal.ZERO;
        BigDecimal computedCost = baseRate.add(perKgRate.multiply(computedWeight))
                .setScale(2, RoundingMode.HALF_UP);

        this.totalWeightKg = computedWeight;
        this.totalCost = computedCost;
        if (carrierService.getEstimatedDeliveryDays() > 0) {
            this.estimatedDeliveryAt = Instant.now().plus(carrierService.getEstimatedDeliveryDays(), ChronoUnit.DAYS);
        }
        this.totalsCalculated = true;
        return this;
    }

    @Override
    public Shipment build() {
        if (!totalsCalculated) {
            calculateTotals();
        }
        return Shipment.builder()
                .userId(userId)
                .senderAddress(senderAddress)
                .recipientAddress(recipientAddress)
                .carrierCode(carrierService.getCarrierCode())
                .serviceTier(carrierService.getServiceTier())
                .parcels(new ArrayList<>(parcels))
                .totalWeightKg(totalWeightKg)
                .totalCost(totalCost)
                .currency("USD")
                .status(ShipmentStatus.CREATED)
                .consolidated(consolidated)
                .estimatedDeliveryAt(estimatedDeliveryAt)
                .build();
    }

    private void validateReadyForCalculation() {
        if (userId == null) {
            throw new BadRequestException("Builder must be initialized with reset(userId)");
        }
        if (senderAddress == null) {
            throw new BadRequestException("Sender address is required");
        }
        if (recipientAddress == null) {
            throw new BadRequestException("Recipient address is required");
        }
        if (carrierService == null) {
            throw new BadRequestException("Carrier service is required");
        }
        if (parcels.isEmpty()) {
            throw new BadRequestException("At least one parcel is required");
        }
    }
}
