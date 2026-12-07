package com.shipmentplatform.yourapp.pattern.composite;

import java.math.BigDecimal;
import java.util.List;

// Composite pattern component for single parcels and consolidated bundles
public interface ShipmentComponent {

    String getName();

    BigDecimal getTotalWeightKg();

    BigDecimal getTotalDeclaredValue();

    boolean containsHazmat();

    int getParcelCount();

    boolean isComposite();

    default List<ShipmentComponent> getChildren() {
        return List.of();
    }
}
