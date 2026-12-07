package com.shipmentplatform.yourapp.pattern.composite;

import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Composite node in the Composite pattern representing a shipment or
 * consolidated bundle containing nested {@link ShipmentComponent} children.
 */
@Getter
public class ConsolidatedShipment implements ShipmentComponent {

    private final Long shipmentId;
    private final String trackingNumber;
    private final String name;
    private final String carrierCode;
    private final String serviceCode;
    private final List<ShipmentComponent> children = new ArrayList<>();

    public ConsolidatedShipment(
            Long shipmentId,
            String trackingNumber,
            String name,
            String carrierCode,
            String serviceCode
    ) {
        this.shipmentId = shipmentId;
        this.trackingNumber = trackingNumber;
        this.name = name;
        this.carrierCode = carrierCode;
        this.serviceCode = serviceCode;
    }

    public void addComponent(ShipmentComponent component) {
        if (component != null) {
            children.add(component);
        }
    }

    public void removeComponent(ShipmentComponent component) {
        children.remove(component);
    }

    @Override
    public List<ShipmentComponent> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public BigDecimal getTotalWeightKg() {
        return children.stream()
                .map(ShipmentComponent::getTotalWeightKg)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal getTotalDeclaredValue() {
        return children.stream()
                .map(ShipmentComponent::getTotalDeclaredValue)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean containsHazmat() {
        return children.stream().anyMatch(ShipmentComponent::containsHazmat);
    }

    @Override
    public int getParcelCount() {
        return children.stream()
                .mapToInt(ShipmentComponent::getParcelCount)
                .sum();
    }

    @Override
    public boolean isComposite() {
        return true;
    }

    /**
     * Builds a {@link ConsolidatedShipment} component tree from a {@link Shipment}
     * and its resolved child shipments.
     */
    public static ConsolidatedShipment fromShipment(Shipment shipment, List<Shipment> childShipments) {
        String label = shipment.getBundleName() != null && !shipment.getBundleName().isBlank()
                ? shipment.getBundleName()
                : shipment.getTrackingNumber();

        ConsolidatedShipment composite = new ConsolidatedShipment(
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                label,
                shipment.getCarrierCode(),
                shipment.getServiceCode()
        );

        if (shipment.getParcels() != null) {
            for (ParcelItem parcel : shipment.getParcels()) {
                composite.addComponent(new SingleParcel(parcel));
            }
        }

        if (childShipments != null) {
            for (Shipment child : childShipments) {
                composite.addComponent(fromShipment(child, List.of()));
            }
        }

        return composite;
    }
}
