package com.shipmentplatform.yourapp.address.controller;

import com.shipmentplatform.yourapp.common.config.OpenApiConfig;
import com.shipmentplatform.yourapp.address.dto.CreateAddressRequest;
import com.shipmentplatform.yourapp.address.dto.UpdateAddressRequest;
import com.shipmentplatform.yourapp.address.dto.AddressResponse;
import com.shipmentplatform.yourapp.common.web.ApiErrorResponse;
import com.shipmentplatform.yourapp.common.web.ApiResponse;
import com.shipmentplatform.yourapp.address.model.AddressType;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import com.shipmentplatform.yourapp.address.service.AddressService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@Tag(name = "Address Book", description = "Manage saved sender and recipient addresses")
public class AddressController {

    private final AddressService addressService;

    @Operation(summary = "Create an address in the user's address book")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Address created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient permissions",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('MERCHANT', 'CUSTOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<AddressResponse>> createAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateAddressRequest request
    ) {
        AddressResponse created = addressService.createAddress(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Address created successfully", created));
    }

    @Operation(summary = "List addresses with optional type and search filters")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Addresses retrieved")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<List<AddressResponse>>> listAddresses(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) AddressType type,
            @RequestParam(required = false) String search
    ) {
        List<AddressResponse> addresses = addressService.listAddresses(currentUser, type, search);
        return ResponseEntity.ok(ApiResponse.ok("Addresses retrieved successfully", addresses));
    }

    @Operation(summary = "Update an address (owner or ADMIN)")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Address updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not owner or ADMIN",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Address not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{addressId}")
    public ResponseEntity<ApiResponse<AddressResponse>> updateAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String addressId,
            @Valid @RequestBody UpdateAddressRequest request
    ) {
        AddressResponse updated = addressService.updateAddress(currentUser, addressId, request);
        return ResponseEntity.ok(ApiResponse.ok("Address updated successfully", updated));
    }

    @Operation(summary = "Delete an address (owner or ADMIN)")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Address deleted"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not owner or ADMIN",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Address not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String addressId
    ) {
        addressService.deleteAddress(currentUser, addressId);
        return ResponseEntity.noContent().build();
    }
}
