package com.shipmentplatform.yourapp.shipment.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Embedded item representing an individual parcel inside a shipment.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelItem {

    @NotBlank(message = "Parcel description is required")
    private String description;

    private String sku;

    @Min(value = 1, message = "Quantity must be at least 1")
    @Builder.Default
    private int quantity = 1;

    @NotNull(message = "Weight is required")
    @DecimalMin(value = "0.01", message = "Weight must be greater than 0.01 kg")
    private BigDecimal weightKg;

    @NotNull(message = "Length is required")
    @DecimalMin(value = "0.1", message = "Length must be positive")
    private BigDecimal lengthCm;

    @NotNull(message = "Width is required")
    @DecimalMin(value = "0.1", message = "Width must be positive")
    private BigDecimal widthCm;

    @NotNull(message = "Height is required")
    @DecimalMin(value = "0.1", message = "Height must be positive")
    private BigDecimal heightCm;

    @DecimalMin(value = "0.00", message = "Declared value cannot be negative")
    @Builder.Default
    private BigDecimal declaredValue = BigDecimal.ZERO;

    @Builder.Default
    private Boolean hazmat = false;

    public boolean isHazmat() {
        return Boolean.TRUE.equals(hazmat);
    }
}
