package com.shipmentplatform.yourapp.tracking.controller;

import com.shipmentplatform.yourapp.common.config.OpenApiConfig;
import com.shipmentplatform.yourapp.tracking.dto.BulkTrackingImportRequest;
import com.shipmentplatform.yourapp.tracking.dto.TrackingEventRequest;
import com.shipmentplatform.yourapp.common.web.ApiErrorResponse;
import com.shipmentplatform.yourapp.common.web.ApiResponse;
import com.shipmentplatform.yourapp.tracking.dto.BulkTrackingImportResponse;
import com.shipmentplatform.yourapp.tracking.dto.TrackingEventResponse;
import com.shipmentplatform.yourapp.tracking.dto.TrackingTimelineResponse;
import com.shipmentplatform.yourapp.tracking.service.TrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tracking")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@Tag(name = "Tracking", description = "Shipment tracking events and lifecycle timeline")
public class TrackingController {

    private final TrackingService trackingService;

    @Operation(summary = "Import or simulate a single tracking event")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Tracking event recorded"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Shipment not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Illegal state transition",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/{trackingNumber}/events")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<ApiResponse<TrackingEventResponse>> recordEvent(
            @PathVariable String trackingNumber,
            @Valid @RequestBody TrackingEventRequest request
    ) {
        TrackingEventResponse response = trackingService.recordSingleEvent(trackingNumber, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Tracking event recorded successfully", response));
    }

    @Operation(summary = "Bulk import simulated tracking events")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Bulk import summary")
    })
    @PostMapping("/events/import")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<ApiResponse<BulkTrackingImportResponse>> bulkImportEvents(
            @Valid @RequestBody BulkTrackingImportRequest request
    ) {
        BulkTrackingImportResponse response = trackingService.importEvents(request);
        return ResponseEntity.ok(ApiResponse.ok("Bulk tracking events processed", response));
    }

    @Operation(summary = "Get shipment tracking timeline")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Tracking timeline retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Shipment not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{trackingNumber}")
    public ResponseEntity<ApiResponse<TrackingTimelineResponse>> getTimeline(
            @PathVariable String trackingNumber
    ) {
        TrackingTimelineResponse timeline = trackingService.getTimeline(trackingNumber);
        return ResponseEntity.ok(ApiResponse.ok("Tracking timeline retrieved successfully", timeline));
    }
}
