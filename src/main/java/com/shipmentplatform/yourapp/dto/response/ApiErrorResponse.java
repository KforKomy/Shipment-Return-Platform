package com.shipmentplatform.yourapp.dto.response;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(
        boolean success,
        int statusCode,
        String message,
        List<String> errors,
        Instant timestamp
) {
    public static ApiErrorResponse of(int statusCode, String message, List<String> errors) {
        return new ApiErrorResponse(false, statusCode, message, errors, Instant.now());
    }
}
