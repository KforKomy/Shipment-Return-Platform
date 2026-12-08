package com.shipmentplatform.yourapp.exception;

import org.springframework.http.HttpStatus;

public class UnprocessableEntityException extends ApiException {

    public UnprocessableEntityException(String message) {
        super(HttpStatus.valueOf(422), message);
    }
}
