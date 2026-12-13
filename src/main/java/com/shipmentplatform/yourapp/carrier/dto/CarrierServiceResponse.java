package com.shipmentplatform.yourapp.carrier.dto;

import java.math.BigDecimal;

public record CarrierServiceResponse(String serviceCode, String name, BigDecimal maxWeightKg) {}
