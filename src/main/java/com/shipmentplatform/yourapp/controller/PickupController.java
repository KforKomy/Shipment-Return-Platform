package com.shipmentplatform.yourapp.controller;

import com.shipmentplatform.yourapp.common.dto.ApiResponse;
import com.shipmentplatform.yourapp.common.dto.PagedResponse;
import com.shipmentplatform.yourapp.dto.request.CancelPickupRequest;
import com.shipmentplatform.yourapp.dto.request.ReschedulePickupRequest;
import com.shipmentplatform.yourapp.dto.request.SchedulePickupRequest;
import com.shipmentplatform.yourapp.dto.response.PickupAuditLogResponse;
import com.shipmentplatform.yourapp.dto.response.PickupResponse;
import com.shipmentplatform.yourapp.model.enums.PickupStatus;
import com.shipmentplatform.yourapp.service.PickupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/pickups")
@RequiredArgsConstructor
public class PickupController {

    private final PickupService pickupService;

    @PostMapping
    public ResponseEntity<ApiResponse<PickupResponse>> schedulePickup(
            @Valid @RequestBody SchedulePickupRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "101") Long userId,
            @RequestHeader(value = "X-User-Email", defaultValue = "dispatcher@platform.com") String executedBy) {

        PickupResponse response = pickupService.schedulePickup(request, userId, executedBy);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Pickup scheduled successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<PickupResponse>>> listPickups(
            @RequestParam(required = false) PickupStatus status,
            @RequestParam(required = false) String carrierCode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduledDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {

        PagedResponse<PickupResponse> response = pickupService.listPickups(status, carrierCode, scheduledDate, page, limit);
        return ResponseEntity.ok(ApiResponse.ok("Pickups retrieved successfully", response));
    }

    @PatchMapping("/{pickupId}/reschedule")
    public ResponseEntity<ApiResponse<PickupResponse>> reschedulePickup(
            @PathVariable Long pickupId,
            @Valid @RequestBody ReschedulePickupRequest request,
            @RequestHeader(value = "X-User-Email", defaultValue = "dispatcher@platform.com") String executedBy) {

        PickupResponse response = pickupService.reschedulePickup(pickupId, request, executedBy);
        return ResponseEntity.ok(ApiResponse.ok("Pickup rescheduled successfully", response));
    }

    @PatchMapping("/{pickupId}/cancel")
    public ResponseEntity<ApiResponse<PickupResponse>> cancelPickup(
            @PathVariable Long pickupId,
            @Valid @RequestBody CancelPickupRequest request,
            @RequestHeader(value = "X-User-Email", defaultValue = "dispatcher@platform.com") String executedBy) {

        PickupResponse response = pickupService.cancelPickup(pickupId, request, executedBy);
        return ResponseEntity.ok(ApiResponse.ok("Pickup cancelled successfully", response));
    }

    @PostMapping("/{pickupId}/undo")
    public ResponseEntity<ApiResponse<PickupResponse>> undoLastPickupCommand(
            @PathVariable Long pickupId,
            @RequestHeader(value = "X-User-Email", defaultValue = "dispatcher@platform.com") String executedBy) {

        PickupResponse response = pickupService.undoLastOperation(pickupId, executedBy);
        return ResponseEntity.ok(ApiResponse.ok("Last pickup operation undone successfully", response));
    }

    @GetMapping("/{pickupId}/audit-log")
    public ResponseEntity<ApiResponse<List<PickupAuditLogResponse>>> getAuditLog(
            @PathVariable Long pickupId) {

        List<PickupAuditLogResponse> auditLog = pickupService.getAuditLog(pickupId);
        return ResponseEntity.ok(ApiResponse.ok("Pickup audit log retrieved successfully", auditLog));
    }
}