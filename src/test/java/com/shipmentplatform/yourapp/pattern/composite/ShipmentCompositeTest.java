package com.shipmentplatform.yourapp.pattern.composite;

import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShipmentCompositeTest {

    @Test
    void singleParcelCalculatesWeightValueAndHazmat() {
        ParcelItem item = ParcelItem.builder()
                .description("Lithium Battery Pack")
                .sku("BAT-100")
                .quantity(2)
                .weightKg(new BigDecimal("1.50"))
                .lengthCm(new BigDecimal("20"))
                .widthCm(new BigDecimal("15"))
                .heightCm(new BigDecimal("10"))
                .declaredValue(new BigDecimal("60.00"))
                .hazmat(true)
                .build();

        SingleParcel leaf = new SingleParcel(item);

        assertFalse(leaf.isComposite());
        assertEquals(2, leaf.getParcelCount());
        assertEquals(new BigDecimal("3.00"), leaf.getTotalWeightKg());
        assertEquals(new BigDecimal("120.00"), leaf.getTotalDeclaredValue());
        assertTrue(leaf.containsHazmat());
    }

    @Test
    void consolidatedShipmentRecursivelyAggregatesNestedComponents() {
        ParcelItem keyboard = ParcelItem.builder()
                .description("Mechanical Keyboard")
                .quantity(1)
                .weightKg(new BigDecimal("1.20"))
                .lengthCm(new BigDecimal("36"))
                .widthCm(new BigDecimal("15"))
                .heightCm(new BigDecimal("5"))
                .declaredValue(new BigDecimal("120.00"))
                .hazmat(false)
                .build();

        ParcelItem battery = ParcelItem.builder()
                .description("Power Bank")
                .quantity(2)
                .weightKg(new BigDecimal("0.40"))
                .lengthCm(new BigDecimal("12"))
                .widthCm(new BigDecimal("8"))
                .heightCm(new BigDecimal("3"))
                .declaredValue(new BigDecimal("40.00"))
                .hazmat(true)
                .build();

        Shipment child1 = Shipment.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .carrierCode("DHL_SIM")
                .serviceCode("STANDARD_GROUND")
                .parcels(List.of(keyboard))
                .build();

        Shipment child2 = Shipment.builder()
                .shipmentId(5002L)
                .trackingNumber("TRK-DHL-5002")
                .carrierCode("DHL_SIM")
                .serviceCode("STANDARD_GROUND")
                .parcels(List.of(battery))
                .build();

        Shipment master = Shipment.builder()
                .shipmentId(6001L)
                .trackingNumber("TRK-BUNDLE-6001")
                .bundleName("Cairo Batch")
                .carrierCode("DHL_SIM")
                .serviceCode("STANDARD_GROUND")
                .isConsolidated(true)
                .build();

        ConsolidatedShipment tree = ConsolidatedShipment.fromShipment(master, List.of(child1, child2));

        assertTrue(tree.isComposite());
        assertEquals(2, tree.getChildren().size());
        assertEquals(3, tree.getParcelCount());
        assertEquals(new BigDecimal("2.00"), tree.getTotalWeightKg());
        assertEquals(new BigDecimal("200.00"), tree.getTotalDeclaredValue());
        assertTrue(tree.containsHazmat());
    }
}
