package com.shipmentplatform.yourapp.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record QuoteCompareRequest(
        @NotBlank(message = "originAddressId is required") String originAddressId,
        @NotBlank(message = "destinationAddressId is required") String destinationAddressId,
        @NotNull(message = "distanceKm is required")
        @DecimalMin(value = "0.0", message = "distanceKm must not be negative") BigDecimal distanceKm,
        @NotEmpty(message = "At least one package is required") List<@Valid PackageRequest> packages,
        @NotEmpty(message = "At least one carrier option is required") List<@Valid CarrierOption> carrierOptions,
        List<String> optionalServices) {

    public record PackageRequest(
            @NotNull @DecimalMin(value = "0.01", message = "Weight must be greater than 0.01 kg") BigDecimal weightKg,
            @NotNull @Positive(message = "lengthCm must be positive") BigDecimal lengthCm,
            @NotNull @Positive(message = "widthCm must be positive") BigDecimal widthCm,
            @NotNull @Positive(message = "heightCm must be positive") BigDecimal heightCm) {}

    public record CarrierOption(
            @NotBlank(message = "carrierCode is required") String carrierCode,
            @NotEmpty(message = "At least one serviceCode is required per carrier") List<@NotBlank String> serviceCodes) {}
}
