package com.shipmentplatform.yourapp.pattern.builder;

import com.shipmentplatform.yourapp.model.Address;
import com.shipmentplatform.yourapp.model.CarrierService;
import com.shipmentplatform.yourapp.model.Parcel;
import com.shipmentplatform.yourapp.model.Shipment;

import java.util.List;

/**
 * GoF Builder Pattern (Builder): Defines step-by-step construction and validation
 * of a Shipment aggregate before it is persisted.
 */
public interface ShipmentBuilder {

    ShipmentBuilder reset(String userId);

    ShipmentBuilder withSenderAddress(Address senderAddress);

    ShipmentBuilder withRecipientAddress(Address recipientAddress);

    ShipmentBuilder withCarrierService(CarrierService carrierService);

    ShipmentBuilder addParcel(Parcel parcel);

    ShipmentBuilder addParcels(List<Parcel> parcels);

    ShipmentBuilder consolidated(boolean consolidated);

    ShipmentBuilder calculateTotals();

    Shipment build();
}
