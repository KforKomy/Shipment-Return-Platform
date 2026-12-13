package com.shipmentplatform.yourapp.pattern.builder;

import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.common.sequence.SequenceGeneratorService;
import com.shipmentplatform.yourapp.pattern.decorator.RateDecoratorService;
import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipmentBuilderAndDirectorTest {

    @Mock
    private SequenceGeneratorService sequenceGeneratorService;

    private final RateDecoratorService rateDecoratorService = new RateDecoratorService();
    private ShipmentDirector shipmentDirector;

    @BeforeEach
    void setUp() {
        shipmentDirector = new ShipmentDirector(sequenceGeneratorService, rateDecoratorService);
    }

    @Test
    void constructSingleShipmentAppliesDecoratorAndCompositeTotals() {
        when(sequenceGeneratorService.generateSequence(Shipment.SEQUENCE_NAME)).thenReturn(5001L);

        ParcelItem parcel = ParcelItem.builder()
                .description("Mechanical Keyboard")
                .sku("KB-87")
                .quantity(1)
                .weightKg(new BigDecimal("1.20"))
                .lengthCm(new BigDecimal("36"))
                .widthCm(new BigDecimal("15"))
                .heightCm(new BigDecimal("5"))
                .declaredValue(new BigDecimal("250.00"))
                .hazmat(false)
                .build();

        Shipment shipment = shipmentDirector.constructSingleShipment(
                "q_101",
                101L,
                "omar@store.com",
                12L,
                45L,
                "DHL_SIM",
                "EXPRESS_NEXT_DAY",
                List.of("INSURANCE"),
                List.of(parcel),
                new BigDecimal("15.00"),
                new BigDecimal("17.28"),
                "USD"
        );

        assertEquals(5001L, shipment.getShipmentId());
        assertEquals("TRK-DHL-5001", shipment.getTrackingNumber());
        assertEquals(ShipmentStatus.LABEL_CREATED, shipment.getStatus());
        assertFalse(shipment.isConsolidated());
        assertEquals(new BigDecimal("1.20"), shipment.getTotalWeightKg());
        assertEquals(new BigDecimal("250.00"), shipment.getTotalDeclaredValue());
        // 2% of 250.00 = 5.00
        assertEquals(new BigDecimal("5.00"), shipment.getOptionalServicesCost());
        assertEquals(new BigDecimal("37.28"), shipment.getTotalCost());
        assertEquals(List.of("INSURANCE"), shipment.getOptionalServices());
    }

    @Test
    void constructConsolidatedShipmentAggregatesChildrenAndAppliesDiscount() {
        when(sequenceGeneratorService.generateSequence(Shipment.SEQUENCE_NAME)).thenReturn(6001L);

        Shipment child1 = createChild(5001L, "DHL_SIM", "STANDARD_GROUND", "5.00", "10.00", "10.00", false);
        Shipment child2 = createChild(5002L, "DHL_SIM", "STANDARD_GROUND", "3.50", "10.00", "10.00", true);

        Shipment master = shipmentDirector.constructConsolidatedShipment(
                "Cairo North Daily Batch #4",
                101L,
                "omar@store.com",
                12L,
                88L,
                "DHL_SIM",
                "STANDARD_GROUND",
                List.of(5001L, 5002L),
                List.of(child1, child2),
                List.of(),
                new BigDecimal("500.00"),
                "USD"
        );

        assertEquals(6001L, master.getShipmentId());
        assertEquals("TRK-BUNDLE-6001", master.getTrackingNumber());
        assertTrue(master.isConsolidated());
        assertTrue(master.isContainsHazmat());
        assertEquals(new BigDecimal("8.50"), master.getTotalWeightKg());
        assertEquals(List.of(5001L, 5002L), master.getChildShipmentIds());
        // (10+10)*0.90 + (10+10)*0.90 = 18.00 + 18.00 = 36.00
        assertEquals(new BigDecimal("36.00"), master.getTotalCost());
    }

    @Test
    void consolidateThrowsWhenChildShipmentIsMissing() {
        Shipment child1 = createChild(5001L, "DHL_SIM", "STANDARD_GROUND", "5.00", "10.00", "10.00", false);

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                shipmentDirector.constructConsolidatedShipment(
                        "Batch", 101L, "omar@store.com", 12L, 88L,
                        "DHL_SIM", "STANDARD_GROUND",
                        List.of(5001L, 5002L),
                        List.of(child1),
                        List.of(),
                        new BigDecimal("500.00"),
                        "USD"
                )
        );
        assertTrue(ex.getMessage().contains("5002"));
    }

    @Test
    void consolidateThrowsWhenCarrierMismatches() {
        when(sequenceGeneratorService.generateSequence(Shipment.SEQUENCE_NAME)).thenReturn(6001L);
        Shipment child1 = createChild(5001L, "ARAMEX_SIM", "STANDARD_GROUND", "5.00", "10.00", "10.00", false);

        assertThrows(BadRequestException.class, () ->
                shipmentDirector.constructConsolidatedShipment(
                        "Batch", 101L, "omar@store.com", 12L, 88L,
                        "DHL_SIM", "STANDARD_GROUND",
                        List.of(5001L),
                        List.of(child1),
                        List.of(),
                        new BigDecimal("500.00"),
                        "USD"
                )
        );
    }

    @Test
    void consolidateThrowsWhenServiceMismatches() {
        when(sequenceGeneratorService.generateSequence(Shipment.SEQUENCE_NAME)).thenReturn(6001L);
        Shipment child1 = createChild(5001L, "DHL_SIM", "EXPRESS_NEXT_DAY", "5.00", "10.00", "10.00", false);

        assertThrows(BadRequestException.class, () ->
                shipmentDirector.constructConsolidatedShipment(
                        "Batch", 101L, "omar@store.com", 12L, 88L,
                        "DHL_SIM", "STANDARD_GROUND",
                        List.of(5001L),
                        List.of(child1),
                        List.of(),
                        new BigDecimal("500.00"),
                        "USD"
                )
        );
    }

    @Test
    void consolidateThrowsWhenWeightExceedsContainerLimit() {
        when(sequenceGeneratorService.generateSequence(Shipment.SEQUENCE_NAME)).thenReturn(6001L);
        Shipment heavyChild = createChild(5001L, "DHL_SIM", "STANDARD_GROUND", "60.00", "10.00", "10.00", false);

        assertThrows(BadRequestException.class, () ->
                shipmentDirector.constructConsolidatedShipment(
                        "Batch", 101L, "omar@store.com", 12L, 88L,
                        "DHL_SIM", "STANDARD_GROUND",
                        List.of(5001L),
                        List.of(heavyChild),
                        List.of(),
                        new BigDecimal("50.00"),
                        "USD"
                )
        );
    }

    private Shipment createChild(
            Long id,
            String carrier,
            String service,
            String weightKg,
            String baseCost,
            String weightCost,
            boolean hazmat
    ) {
        return Shipment.builder()
                .shipmentId(id)
                .trackingNumber("TRK-" + id)
                .carrierCode(carrier)
                .serviceCode(service)
                .status(ShipmentStatus.LABEL_CREATED)
                .baseCost(new BigDecimal(baseCost))
                .weightAndDistanceCost(new BigDecimal(weightCost))
                .parcels(List.of(ParcelItem.builder()
                        .description("Item")
                        .quantity(1)
                        .weightKg(new BigDecimal(weightKg))
                        .lengthCm(new BigDecimal("10"))
                        .widthCm(new BigDecimal("10"))
                        .heightCm(new BigDecimal("10"))
                        .declaredValue(new BigDecimal("50.00"))
                        .hazmat(hazmat)
                        .build()))
                .build();
    }
}
