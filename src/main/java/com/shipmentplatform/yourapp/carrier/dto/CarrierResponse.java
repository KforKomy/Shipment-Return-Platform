package com.shipmentplatform.yourapp.carrier.dto;

import java.util.List;

public record CarrierResponse(String carrierCode, String carrierName, List<CarrierServiceResponse> services) {}
