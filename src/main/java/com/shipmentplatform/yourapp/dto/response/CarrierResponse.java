package com.shipmentplatform.yourapp.dto.response;

import java.util.List;

public record CarrierResponse(String carrierCode, String carrierName, List<CarrierServiceResponse> services) {}
