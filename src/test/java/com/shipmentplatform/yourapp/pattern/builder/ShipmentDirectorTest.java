package com.shipmentplatform.yourapp.pattern.builder;

import com.shipmentplatform.yourapp.exception.BadRequestException;
import com.shipmentplatform.yourapp.exception.UnprocessableEntityException;
import com.shipmentplatform.yourapp.model.Address;
import com.shipmentplatform.yourapp.model.AddressType;
import com.shipmentplatform.yourapp.model.CarrierService;
import com.shipmentplatform.yourapp.model.Parcel;
import com.shipmentplatform.yourapp.model.Shipment;
import com.shipmentplatform.yourapp.model.ShipmentStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShipmentDirectorTest {

    private final ShipmentDirector director = new ShipmentDirector();

    private final Address sender = Address.builder()
            .addressId("s1").userId("u1").city("Cairo").country("EG").addressType(AddressType.SENDER).build();
    private final Address recipient = Address.builder()
            .addressId("r1").userId("u1").city("Alexandria").country("EG").addressType(AddressType.RECIPIENT).build();

    private final CarrierService activeCarrier = CarrierService.builder()
            .carrierCode("DHL_SIM")
            .carrierName("DHL Express Sim")
            .serviceTier("EXPRESS")
            .baseRate(new BigDecimal("10.00"))
            .perKgRate(new BigDecimal("5.00"))
            .maxWeightKg(new BigDecimal("20.00"))
            .estimatedDeliveryDays(2)
            .active(true)
            .build();

    @Test
    void constructSingleShipment_assemblesAndCalculatesTotals() {
        Parcel parcel = Parcel.builder()
                .description("Electronics")
                .weightKg(new BigDecimal("2.50"))
                .fragile(true)
                .build();

        Shipment shipment = director.constructSingleShipment("u1", sender, recipient, activeCarrier, parcel);

        assertThat(shipment.getUserId()).isEqualTo("u1");
        assertThat(shipment.getCarrierCode()).isEqualTo("DHL_SIM");
        assertThat(shipment.getTotalWeightKg()).isEqualByComparingTo("2.50");
        assertThat(shipment.getTotalCost()).isEqualByComparingTo("22.50");
        assertThat(shipment.isConsolidated()).isFalse();
        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(shipment.getParcels()).hasSize(1);
    }

    @Test
    void constructConsolidatedShipment_combinesParcels() {
        List<Parcel> parcels = List.of(
                Parcel.builder().description("Box 1").weightKg(new BigDecimal("3.00")).build(),
                Parcel.builder().description("Box 2").weightKg(new BigDecimal("4.50")).build()
        );

        Shipment shipment = director.constructConsolidatedShipment("u1", sender, recipient, activeCarrier, parcels);

        assertThat(shipment.isConsolidated()).isTrue();
        assertThat(shipment.getParcels()).hasSize(2);
        assertThat(shipment.getTotalWeightKg()).isEqualByComparingTo("7.50");
        assertThat(shipment.getTotalCost()).isEqualByComparingTo("47.50");
    }

    @Test
    void constructConsolidatedShipment_exceedingCarrierMaxWeight_throws422() {
        List<Parcel> heavyParcels = List.of(
                Parcel.builder().description("Heavy 1").weightKg(new BigDecimal("12.00")).build(),
                Parcel.builder().description("Heavy 2").weightKg(new BigDecimal("10.00")).build()
        );

        assertThatThrownBy(() -> director.constructConsolidatedShipment("u1", sender, recipient, activeCarrier, heavyParcels))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("exceeds carrier limit");
    }

    @Test
    void constructConsolidatedShipment_singleParcel_throwsBadRequest() {
        List<Parcel> oneParcel = List.of(Parcel.builder().description("Box").weightKg(new BigDecimal("1.00")).build());

        assertThatThrownBy(() -> director.constructConsolidatedShipment("u1", sender, recipient, activeCarrier, oneParcel))
                .isInstanceOf(BadRequestException.class);
    }
}
