package com.shipmentplatform.yourapp.returns.dto;

import com.shipmentplatform.yourapp.returns.model.enums.ClaimStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResolveClaimRequest {

    @NotNull(message = "resolution is required (APPROVED or REJECTED)")
    private ClaimStatus resolution;

    @NotNull(message = "approvedPayoutAmount is required")
    @DecimalMin(value = "0.00", message = "approvedPayoutAmount cannot be negative")
    private BigDecimal approvedPayoutAmount;

    @NotBlank(message = "adminNotes is required")
    private String adminNotes;
}