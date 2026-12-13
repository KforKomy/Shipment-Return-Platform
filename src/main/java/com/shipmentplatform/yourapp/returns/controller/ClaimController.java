package com.shipmentplatform.yourapp.returns.controller;

import com.shipmentplatform.yourapp.common.dto.ApiResponse;
import com.shipmentplatform.yourapp.common.dto.PagedResponse;
import com.shipmentplatform.yourapp.returns.dto.CreateClaimRequest;
import com.shipmentplatform.yourapp.returns.dto.ResolveClaimRequest;
import com.shipmentplatform.yourapp.returns.dto.ClaimResponse;
import com.shipmentplatform.yourapp.returns.service.ClaimService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimService claimService;

    @PostMapping
    public ResponseEntity<ApiResponse<ClaimResponse>> submitClaim(
            @Valid @RequestBody CreateClaimRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "101") Long userId) {

        ClaimResponse response = claimService.submitClaim(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Claim submitted for review", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<ClaimResponse>>> listClaims(
            @RequestHeader(value = "X-User-Id", defaultValue = "101") Long userId,
            @RequestHeader(value = "X-User-Role", defaultValue = "MERCHANT") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {

        PagedResponse<ClaimResponse> response = claimService.listClaims(userId, role, page, limit);
        return ResponseEntity.ok(ApiResponse.ok("Claims retrieved successfully", response));
    }

    @PatchMapping("/{claimId}/resolve")
    public ResponseEntity<ApiResponse<ClaimResponse>> resolveClaim(
            @PathVariable Long claimId,
            @Valid @RequestBody ResolveClaimRequest request) {

        ClaimResponse response = claimService.resolveClaim(claimId, request);
        return ResponseEntity.ok(ApiResponse.ok("Claim resolved successfully", response));
    }
}