package com.shipmentplatform.yourapp.pattern.builder;

import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.shipment.model.ParcelItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Builder variant that validates every parcel as soon as it is added
 * (fail fast), then defers the rest of the validation and pricing
 * to ShipmentBuilder.build().
 */
public class StandardShipmentBuilder extends ShipmentBuilder {

    private final List<ParcelItem> addedParcels = new ArrayList<>();

    public StandardShipmentBuilder addParcel(ParcelItem parcel) {
        validateParcel(parcel);
        addedParcels.add(parcel);
        super.parcels(addedParcels);
        return this;
    }

    public StandardShipmentBuilder addParcels(List<ParcelItem> parcels) {
        if (parcels == null || parcels.isEmpty()) {
            throw new BadRequestException("At least one parcel is required");
        }
        parcels.forEach(this::addParcel);
        return this;
    }

    @Override
    public ShipmentBuilder parcels(List<ParcelItem> parcels) {
        addedParcels.clear();
        if (parcels != null) {
            parcels.forEach(StandardShipmentBuilder::validateParcel);
            addedParcels.addAll(parcels);
        }
        return super.parcels(addedParcels);
    }

    private static void validateParcel(ParcelItem parcel) {
        if (parcel == null) {
            throw new BadRequestException("Parcel cannot be null");
        }
        if (parcel.getWeightKg() == null || parcel.getWeightKg().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Parcel weight must be greater than zero");
        }
    }
}