package com.shipmentplatform.yourapp.pattern.builder;

import com.shipmentplatform.yourapp.exception.BadRequestException;
import com.shipmentplatform.yourapp.model.Address;
import com.shipmentplatform.yourapp.model.CarrierService;
import com.shipmentplatform.yourapp.model.Parcel;
import com.shipmentplatform.yourapp.model.Shipment;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Supplier;

/**
 * GoF Builder Pattern (Director): Orchestrates ShipmentBuilder steps for
 * single shipments (POST /shipments) and consolidated shipments (POST /shipments/consolidate).
 */
@Component
public class ShipmentDirector {

    private final Supplier<ShipmentBuilder> builderFactory;

    public ShipmentDirector() {
        this(StandardShipmentBuilder::new);
    }

    public ShipmentDirector(Supplier<ShipmentBuilder> builderFactory) {
        this.builderFactory = builderFactory;
    }

    public Shipment constructSingleShipment(
            String userId,
            Address senderAddress,
            Address recipientAddress,
            CarrierService carrierService,
            Parcel parcel
    ) {
        return builderFactory.get()
                .reset(userId)
                .withSenderAddress(senderAddress)
                .withRecipientAddress(recipientAddress)
                .withCarrierService(carrierService)
                .addParcel(parcel)
                .consolidated(false)
                .calculateTotals()
                .build();
    }

    public Shipment constructConsolidatedShipment(
            String userId,
            Address senderAddress,
            Address recipientAddress,
            CarrierService carrierService,
            List<Parcel> parcels
    ) {
        if (parcels == null || parcels.size() < 2) {
            throw new BadRequestException("Consolidated shipment requires at least 2 parcels");
        }
        return builderFactory.get()
                .reset(userId)
                .withSenderAddress(senderAddress)
                .withRecipientAddress(recipientAddress)
                .withCarrierService(carrierService)
                .addParcels(parcels)
                .consolidated(true)
                .calculateTotals()
                .build();
    }
}
