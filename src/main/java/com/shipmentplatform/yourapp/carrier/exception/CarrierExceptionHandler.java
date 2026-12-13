package com.shipmentplatform.yourapp.carrier.exception;

import com.shipmentplatform.yourapp.common.web.ApiErrorResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.List;

/**
 * Handles only Amr's two exceptions, using the project's ApiErrorResponse.
 * HIGHEST_PRECEDENCE so it is consulted before GlobalExceptionHandler (which has a catch-all Exception handler).
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CarrierExceptionHandler {

    @ExceptionHandler(InvalidCarrierSelectionException.class)
    public ResponseEntity<ApiErrorResponse> invalidSelection(InvalidCarrierSelectionException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.of(HttpStatus.BAD_REQUEST.value(), ex.getMessage(), ex.getErrors()));
    }

    @ExceptionHandler(CarrierNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> notFound(CarrierNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.of(HttpStatus.NOT_FOUND.value(), ex.getMessage(), List.of(ex.getMessage())));
    }
}
