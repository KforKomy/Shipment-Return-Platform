package com.shipmentplatform.yourapp.carrier.controller;

import com.shipmentplatform.yourapp.common.dto.ApiResponse;
import com.shipmentplatform.yourapp.carrier.dto.AddCarrierServiceRequest;
import com.shipmentplatform.yourapp.carrier.dto.CarrierResponse;
import com.shipmentplatform.yourapp.carrier.dto.CarrierServiceResponse;
import com.shipmentplatform.yourapp.carrier.service.CarrierCatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/carriers")
public class CarrierController {

    private final CarrierCatalogService catalogService;

    public CarrierController(CarrierCatalogService catalogService) { this.catalogService = catalogService; }

    /** 2.1 - any authenticated user. */
    @GetMapping
    public ResponseEntity<ApiResponse<List<CarrierResponse>>> list(
            @RequestParam(defaultValue = "true") boolean activeOnly) {
        return ResponseEntity.ok(ApiResponse.ok("Carriers retrieved successfully",
                catalogService.listCarriers(activeOnly)));
    }

    /** 2.2 - ADMIN only. 201 when the tier is new, 200 when an existing tier was updated. */
    @PostMapping("/{carrierCode}/services")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CarrierServiceResponse>> addOrUpdateService(
            @PathVariable String carrierCode,
            @Valid @RequestBody AddCarrierServiceRequest request) {
        CarrierCatalogService.UpsertResult r = catalogService.addOrUpdateService(carrierCode, request);
        if (r.created()) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.created("Service tier added to carrier catalog", r.service()));
        }
        return ResponseEntity.ok(ApiResponse.ok("Service tier updated", r.service()));
    }
}
