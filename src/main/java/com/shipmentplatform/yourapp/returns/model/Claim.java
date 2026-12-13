package com.shipmentplatform.yourapp.returns.model;

import com.shipmentplatform.yourapp.returns.model.enums.ClaimStatus;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "claims")
public class Claim {

    @Transient
    public static final String SEQUENCE_NAME = "claims_sequence";

    @Id
    private Long claimId;

    @Indexed
    private Long shipmentId;

    @Indexed
    private Long filedByUserId;

    @Indexed
    private Long merchantId;

    private ClaimType claimType;
    private BigDecimal claimedAmount;
    private String description;

    private ClaimStatus status;
    private boolean insuredCoverage;
    private BigDecimal maxPayoutEligible;
    private BigDecimal approvedPayoutAmount;
    private String adminNotes;

    private Instant createdAt;
    private Instant resolvedAt;
}