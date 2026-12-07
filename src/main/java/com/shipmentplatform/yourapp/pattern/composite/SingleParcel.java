package com.shipmentplatform.yourapp.pattern.composite;

import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Leaf node in the Composite pattern representing a single {@link ParcelItem}.
 */
@Getter
public class SingleParcel implements ShipmentComponent {

    private final ParcelItem parcel;

    public SingleParcel(ParcelItem parcel) {
        this.parcel = Objects.requireNonNull(parcel, "ParcelItem must not be null");
    }

    @Override
    public String getName() {
        return parcel.getDescription();
    }

    @Override
    public BigDecimal getTotalWeightKg() {
        BigDecimal weight = parcel.getWeightKg() != null ? parcel.getWeightKg() : BigDecimal.ZERO;
        int qty = Math.max(1, parcel.getQuantity());
        return weight.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal getTotalDeclaredValue() {
        BigDecimal value = parcel.getDeclaredValue() != null ? parcel.getDeclaredValue() : BigDecimal.ZERO;
        int qty = Math.max(1, parcel.getQuantity());
        return value.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean containsHazmat() {
        return parcel.isHazmat();
    }

    @Override
    public int getParcelCount() {
        return Math.max(1, parcel.getQuantity());
    }

    @Override
    public boolean isComposite() {
        return false;
    }
}
