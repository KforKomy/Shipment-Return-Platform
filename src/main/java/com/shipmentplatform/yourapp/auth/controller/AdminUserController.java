package com.shipmentplatform.yourapp.auth.controller;

import com.shipmentplatform.yourapp.common.config.OpenApiConfig;
import com.shipmentplatform.yourapp.auth.dto.CreatePrivilegedUserRequest;
import com.shipmentplatform.yourapp.common.web.ApiErrorResponse;
import com.shipmentplatform.yourapp.common.web.ApiResponse;
import com.shipmentplatform.yourapp.auth.dto.UserResponse;
import com.shipmentplatform.yourapp.auth.service.AuthService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@Tag(name = "Admin User Provisioning", description = "Admin-only endpoints for creating DISPATCHER and ADMIN accounts")
public class AdminUserController {

    private final AuthService authService;

    @Operation(
            summary = "Create an ADMIN or DISPATCHER user",
            description = "Requires ADMIN role. Safely provisions privileged accounts that cannot be created through public registration.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Privileged user created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> createPrivilegedUser(
            @Valid @RequestBody CreatePrivilegedUserRequest request
    ) {
        UserResponse response = authService.createPrivilegedUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Privileged user created successfully", response));
    }
}
