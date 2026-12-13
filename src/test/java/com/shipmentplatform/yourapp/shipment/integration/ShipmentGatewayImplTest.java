package com.shipmentplatform.yourapp.shipment.integration;

import com.shipmentplatform.yourapp.common.exception.ResourceNotFoundException;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import com.shipmentplatform.yourapp.shipment.repository.ShipmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShipmentGatewayImplTest {

    @Mock
    private ShipmentRepository shipmentRepository;

    private ShipmentGatewayImpl gateway;

    @BeforeEach
    void setUp() {
        gateway = new ShipmentGatewayImpl(shipmentRepository);
    }

    @Test
    void findByIdMapsAllGatewayFields() {
        Instant deliveredAt = Instant.parse("2026-12-05T12:00:00Z");
        Shipment shipment = Shipment.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .carrierCode("DHL_SIM")
                .serviceCode("EXPRESS_NEXT_DAY")
                .status(ShipmentStatus.DELIVERED)
                .deliveredAt(deliveredAt)
                .containsHazmat(true)
                .optionalServices(List.of("INSURANCE"))
                .totalDeclaredValue(new BigDecimal("120.00"))
                .totalWeightKg(new BigDecimal("1.20"))
                .build();

        when(shipmentRepository.findById(5001L)).thenReturn(Optional.of(shipment));

        ShipmentGateway.ShipmentDetails details = gateway.findById(5001L).orElseThrow();

        assertEquals(ShipmentStatus.DELIVERED, details.status());
        assertEquals(deliveredAt, details.deliveredAt());
        assertTrue(details.containsHazmat());
        assertEquals(List.of("INSURANCE"), details.optionalServices());
        assertEquals(new BigDecimal("120.00"), details.totalDeclaredValue());
        assertEquals(new BigDecimal("1.20"), details.totalWeightKg());
    }

    @Test
    void markPickupScheduledUpdatesStatusAndSaves() {
        Shipment s1 = Shipment.builder().shipmentId(5001L).status(ShipmentStatus.LABEL_CREATED).build();
        when(shipmentRepository.findByShipmentIdIn(List.of(5001L))).thenReturn(List.of(s1));

        gateway.markPickupScheduled(List.of(5001L));

        assertEquals(ShipmentStatus.PICKUP_SCHEDULED, s1.getStatus());
        verify(shipmentRepository).saveAll(List.of(s1));
    }

    @Test
    void markPickupScheduledThrowsWhenAnyIdMissing() {
        when(shipmentRepository.findByShipmentIdIn(List.of(5001L, 9999L))).thenReturn(List.of(
                Shipment.builder().shipmentId(5001L).status(ShipmentStatus.LABEL_CREATED).build()
        ));

        assertThrows(ResourceNotFoundException.class, () -> gateway.markPickupScheduled(List.of(5001L, 9999L)));
    }

    @Test
    void releasePickupScheduledRevertsOnlyPickupScheduledShipments() {
        Shipment scheduled = Shipment.builder().shipmentId(5001L).status(ShipmentStatus.PICKUP_SCHEDULED).build();
        Shipment inTransit = Shipment.builder().shipmentId(5002L).status(ShipmentStatus.IN_TRANSIT).build();
        when(shipmentRepository.findByShipmentIdIn(List.of(5001L, 5002L))).thenReturn(List.of(scheduled, inTransit));

        gateway.releasePickupScheduled(List.of(5001L, 5002L));

        assertEquals(ShipmentStatus.LABEL_CREATED, scheduled.getStatus());
        assertEquals(ShipmentStatus.IN_TRANSIT, inTransit.getStatus());
        verify(shipmentRepository).saveAll(List.of(scheduled, inTransit));
    }
}
