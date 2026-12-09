package com.shipmentplatform.yourapp.exception;

public class CarrierNotFoundException extends RuntimeException {
    public CarrierNotFoundException(String carrierCode) {
        super("Carrier '" + carrierCode + "' not found");
    }
}
