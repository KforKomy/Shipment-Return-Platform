package com.shipmentplatform.yourapp.returns.dto;

import com.shipmentplatform.yourapp.returns.model.enums.ClaimType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateClaimRequest {

    @NotNull(message = "shipmentId is required")
    private Long shipmentId;

    @NotNull(message = "claimType is required (DAMAGED, LOST, or LATE)")
    private ClaimType claimType;

    @NotNull(message = "claimedAmount is required")
    @DecimalMin(value = "0.01", message = "claimedAmount must be greater than 0")
    private BigDecimal claimedAmount;

    @NotBlank(message = "description is required")
    @Size(max = 1000, message = "description cannot exceed 1000 characters")
    private String description;
}