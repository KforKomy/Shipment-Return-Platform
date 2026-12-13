package com.shipmentplatform.yourapp.quote.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** One call to POST /quotes/compare, persisted so POST /shipments can later validate a quoteId. */
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "quote_sessions")
public class QuoteSession {
    @Id
    private String sessionId;
    private String createdBy;
    @CreatedDate
    private Instant createdAt = Instant.now();
    private String originAddressId;
    private String destinationAddressId;
    private BigDecimal distanceKm;
    private int totalPackages;
    private BigDecimal totalWeightKg;
    private List<String> optionalServices = new ArrayList<>();
    private List<Quote> quotes = new ArrayList<>();
}
