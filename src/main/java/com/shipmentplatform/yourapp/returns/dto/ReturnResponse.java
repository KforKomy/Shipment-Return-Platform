package com.shipmentplatform.yourapp.returns.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.shipmentplatform.yourapp.returns.model.ReturnRequest;
import com.shipmentplatform.yourapp.returns.model.enums.ReturnStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReturnResponse {

    private Long returnId;
    private String rmaNumber;
    private Long originalShipmentId;
    private String reason;
    private String comments;
    private List<Long> itemIds;
    private ReturnStatus status;
    private String returnTrackingNumber;
    private List<String> eligibilityChecksPassed;
    private Instant createdAt;

    public static ReturnResponse from(ReturnRequest entity) {
        return ReturnResponse.builder()
                .returnId(entity.getReturnId())
                .rmaNumber(entity.getRmaNumber())
                .originalShipmentId(entity.getOriginalShipmentId())
                .reason(entity.getReason())
                .comments(entity.getComments())
                .itemIds(entity.getItemIds())
                .status(entity.getStatus())
                .returnTrackingNumber(entity.getReturnTrackingNumber())
                .eligibilityChecksPassed(entity.getEligibilityChecksPassed())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}