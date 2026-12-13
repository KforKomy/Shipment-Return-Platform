package com.shipmentplatform.yourapp.carrier.exception;

public class CarrierNotFoundException extends RuntimeException {
    public CarrierNotFoundException(String carrierCode) {
        super("Carrier '" + carrierCode + "' not found");
    }
}
