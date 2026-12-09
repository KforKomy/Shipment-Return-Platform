package com.shipmentplatform.yourapp.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record QuoteCompareResponse(String quoteSessionId,
                                   int totalPackages,
                                   BigDecimal totalWeightKg,
                                   List<QuoteResponse> quotes,
                                   List<UnavailableOption> unavailableOptions) {

    public record QuoteResponse(String quoteId, String carrierCode, String carrierName,
                                String serviceCode, String serviceName,
                                int estimatedDeliveryDays, Breakdown breakdown) {}

    public record Breakdown(BigDecimal baseCost, BigDecimal weightAndDistanceCost,
                            BigDecimal optionalServicesCost, BigDecimal totalPrice, String currency) {}

    public record UnavailableOption(String carrierCode, String serviceCode, String reason) {}
}
