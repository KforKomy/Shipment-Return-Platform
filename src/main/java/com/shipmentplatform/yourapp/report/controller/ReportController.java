package com.shipmentplatform.yourapp.report.controller;

import com.shipmentplatform.yourapp.common.config.OpenApiConfig;
import com.shipmentplatform.yourapp.common.web.ApiErrorResponse;
import com.shipmentplatform.yourapp.common.web.ApiResponse;
import com.shipmentplatform.yourapp.report.dto.PerformanceReportResponse;
import com.shipmentplatform.yourapp.pattern.facade.PerformanceReportFacade;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@Tag(name = "Reports", description = "Shipping cost and carrier performance analytics")
public class ReportController {

    private final PerformanceReportFacade performanceReportFacade;

    @Operation(summary = "Generate shipping cost and carrier performance report")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Report generated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid date range",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "MERCHANT or ADMIN role required",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/performance")
    @PreAuthorize("hasAnyRole('MERCHANT', 'ADMIN')")
    public ResponseEntity<ApiResponse<PerformanceReportResponse>> getPerformanceReport(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String carrierCode
    ) {
        PerformanceReportResponse report = performanceReportFacade.generatePerformanceReport(
                currentUser, fromDate, toDate, carrierCode
        );
        return ResponseEntity.ok(ApiResponse.ok("Performance report generated successfully", report));
    }
}
