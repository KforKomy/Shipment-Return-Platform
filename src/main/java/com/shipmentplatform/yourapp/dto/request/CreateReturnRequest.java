package com.shipmentplatform.yourapp.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateReturnRequest {

    @NotNull(message = "originalShipmentId is required")
    private Long originalShipmentId;

    @NotBlank(message = "reason is required")
    private String reason;

    @Size(max = 500, message = "comments cannot exceed 500 characters")
    private String comments;

    @NotEmpty(message = "At least one itemId must be selected for return")
    private List<@NotNull(message = "itemId cannot be null") Long> itemIds;
}