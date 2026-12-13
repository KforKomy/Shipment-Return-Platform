package com.shipmentplatform.yourapp.quote.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

/** One priced (carrier, service) result, embedded in a QuoteSession. quoteId is what POST /shipments receives. */
@Getter
@Setter
@NoArgsConstructor
public class Quote {
    private String quoteId;
    private String carrierCode;
    private String carrierName;
    private String serviceCode;
    private String serviceName;
    private int estimatedDeliveryDays;
    private BigDecimal baseCost;
    private BigDecimal weightAndDistanceCost;
    private BigDecimal optionalServicesCost;
    private BigDecimal totalPrice;
    private String currency;
}
