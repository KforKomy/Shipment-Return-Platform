package com.shipmentplatform.yourapp.common.exception;


import java.util.List;

public class BadRequestException extends RuntimeException {

    private final List<String> errors;

    public BadRequestException(String message) {
        super(message);
        this.errors = List.of(message);
    }

    public BadRequestException(String message, List<String> errors) {
        super(message);
        this.errors = errors;
    }

    public List<String> getErrors() {
        return errors;
    }
}

