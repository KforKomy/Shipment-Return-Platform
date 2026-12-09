package com.shipmentplatform.yourapp.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record AddCarrierServiceRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_]+", message = "serviceCode may only contain letters, digits and _") String serviceCode,
        @NotBlank String name,
        @NotNull @DecimalMin("0.00") BigDecimal baseRate,
        @NotNull @DecimalMin("0.00") BigDecimal perKgRate,
        @NotNull @DecimalMin("0.00") BigDecimal perKmRate,
        @NotNull @DecimalMin("0.01") BigDecimal maxWeightKg,
        @NotNull @Min(0) Integer estimatedDays) {}
