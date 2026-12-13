package com.shipmentplatform.yourapp.quote.repository;

import com.shipmentplatform.yourapp.quote.model.QuoteSession;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface QuoteSessionRepository extends MongoRepository<QuoteSession, String> {
    /** Used by POST /shipments (Anas) to resolve a quoteId. */
    Optional<QuoteSession> findByQuotesQuoteId(String quoteId);
}
