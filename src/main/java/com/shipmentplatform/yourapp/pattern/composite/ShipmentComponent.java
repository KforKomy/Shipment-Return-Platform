package com.shipmentplatform.yourapp.pattern.composite;

import java.math.BigDecimal;
import java.util.List;

/**
 * Component interface for the Composite pattern.
 * Uniformly represents both individual parcels ({@link SingleParcel})
 * and nested shipment bundles ({@link ConsolidatedShipment}).
 */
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
