package com.shipmentplatform.yourapp.dto.response;

import java.math.BigDecimal;

public record CarrierServiceResponse(String serviceCode, String name, BigDecimal maxWeightKg) {}
