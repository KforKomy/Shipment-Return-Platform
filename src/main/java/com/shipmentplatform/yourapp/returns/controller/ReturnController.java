package com.shipmentplatform.yourapp.returns.controller;

import com.shipmentplatform.yourapp.common.dto.ApiResponse;
import com.shipmentplatform.yourapp.common.dto.PagedResponse;
import com.shipmentplatform.yourapp.returns.dto.CreateReturnRequest;
import com.shipmentplatform.yourapp.returns.dto.ReturnResponse;
import com.shipmentplatform.yourapp.returns.service.ReturnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/returns")
@RequiredArgsConstructor
public class ReturnController {

    private final ReturnService returnService;

    @PostMapping
    public ResponseEntity<ApiResponse<ReturnResponse>> createReturn(
            @Valid @RequestBody CreateReturnRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "202") Long userId) {

        ReturnResponse response = returnService.createReturn(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Return request approved and RMA generated", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<ReturnResponse>>> listReturns(
            @RequestHeader(value = "X-User-Id", defaultValue = "202") Long userId,
            @RequestHeader(value = "X-User-Role", defaultValue = "CUSTOMER") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {

        PagedResponse<ReturnResponse> response = returnService.listReturns(userId, role, page, limit);
        return ResponseEntity.ok(ApiResponse.ok("Returns retrieved successfully", response));
    }
}