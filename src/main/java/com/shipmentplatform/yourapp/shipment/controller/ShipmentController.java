package com.shipmentplatform.yourapp.shipment.controller;

import com.shipmentplatform.yourapp.common.ApiResponse;
import com.shipmentplatform.yourapp.common.PagedResponse;
import com.shipmentplatform.yourapp.shipment.dto.ConsolidateShipmentRequest;
import com.shipmentplatform.yourapp.shipment.dto.ConsolidateShipmentResponse;
import com.shipmentplatform.yourapp.shipment.dto.CreateShipmentRequest;
import com.shipmentplatform.yourapp.shipment.dto.CreateShipmentResponse;
import com.shipmentplatform.yourapp.shipment.dto.ShipmentDetailResponse;
import com.shipmentplatform.yourapp.shipment.dto.ShipmentSummaryResponse;
import com.shipmentplatform.yourapp.shipment.dto.ShippingLabelResponse;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import com.shipmentplatform.yourapp.shipment.service.ShipmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for Section 3 (Shipment Creation & Consolidation) endpoints.
 */
@RestController
@RequestMapping("/api/v1/shipments")
@RequiredArgsConstructor
public class ShipmentController {

    private final ShipmentService shipmentService;

    @PostMapping
    public ResponseEntity<ApiResponse<CreateShipmentResponse>> createShipment(
            @Valid @RequestBody CreateShipmentRequest request
    ) {
        CreateShipmentResponse response = shipmentService.createShipment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Shipment created successfully", response));
    }

    @PostMapping("/consolidate")
    public ResponseEntity<ApiResponse<ConsolidateShipmentResponse>> consolidateShipments(
            @Valid @RequestBody ConsolidateShipmentRequest request
    ) {
        ConsolidateShipmentResponse response = shipmentService.consolidateShipments(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Consolidated shipment created successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<ShipmentSummaryResponse>>> listShipments(
            @RequestParam(required = false) ShipmentStatus status,
            @RequestParam(required = false) String carrierCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer limit,
            @RequestParam(name = "Limit", required = false) Integer upperLimit
    ) {
        int resolvedLimit = limit != null ? limit : (upperLimit != null ? upperLimit : 10);
        PagedResponse<ShipmentSummaryResponse> response =
                shipmentService.listShipments(status, carrierCode, page, resolvedLimit);
        return ResponseEntity.ok(ApiResponse.ok("Shipments retrieved successfully", response));
    }

    @GetMapping("/{shipmentId}")
    public ResponseEntity<ApiResponse<ShipmentDetailResponse>> getShipmentDetails(
            @PathVariable Long shipmentId
    ) {
        ShipmentDetailResponse response = shipmentService.getShipmentDetails(shipmentId);
        return ResponseEntity.ok(ApiResponse.ok("Shipment retrieved successfully", response));
    }

    @PostMapping("/{shipmentId}/label")
    public ResponseEntity<ApiResponse<ShippingLabelResponse>> generateLabel(
            @PathVariable Long shipmentId,
            @RequestParam(defaultValue = "JSON") String format
    ) {
        ShippingLabelResponse response = shipmentService.generateLabel(shipmentId, format);
        return ResponseEntity.ok(ApiResponse.ok("Shipping label generated successfully", response));
    }
}
