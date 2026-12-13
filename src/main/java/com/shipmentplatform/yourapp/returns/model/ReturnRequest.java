package com.shipmentplatform.yourapp.returns.model;

import com.shipmentplatform.yourapp.returns.model.enums.ReturnStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "returns")
public class ReturnRequest {

    @Transient
    public static final String SEQUENCE_NAME = "returns_sequence";

    @Id
    private Long returnId;

    @Indexed(unique = true)
    private String rmaNumber;

    @Indexed
    private Long originalShipmentId;

    @Indexed
    private Long requestedByUserId;

    @Indexed
    private Long merchantId;

    private String reason;
    private String comments;
    private List<Long> itemIds;

    private ReturnStatus status;
    private String returnTrackingNumber;
    private List<String> eligibilityChecksPassed;

    private Instant createdAt;
}