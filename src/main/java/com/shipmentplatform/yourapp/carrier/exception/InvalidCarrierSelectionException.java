package com.shipmentplatform.yourapp.carrier.exception;

import java.util.List;

public class InvalidCarrierSelectionException extends RuntimeException {
    private final List<String> errors;

    public InvalidCarrierSelectionException(List<String> errors) {
        super("Invalid carrier service selection");
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() { return errors; }
}
