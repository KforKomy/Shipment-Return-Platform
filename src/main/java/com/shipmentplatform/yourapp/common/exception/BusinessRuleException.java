package com.shipmentplatform.yourapp.common.exception;

import lombok.Getter;

import java.util.List;

@Getter
public class BusinessRuleException extends RuntimeException {
    private final List<String> failedChecks;

    public BusinessRuleException(String message) {
        super(message);
        this.failedChecks = List.of(message);
    }

    public BusinessRuleException(String message, List<String> failedChecks) {
        super(message);
        this.failedChecks = failedChecks;
    }
}