package com.shipmentplatform.yourapp.notification.controller;

import com.shipmentplatform.yourapp.common.PagedResponse;
import com.shipmentplatform.yourapp.common.config.OpenApiConfig;
import com.shipmentplatform.yourapp.common.web.ApiErrorResponse;
import com.shipmentplatform.yourapp.common.web.ApiResponse;
import com.shipmentplatform.yourapp.notification.dto.NotificationResponse;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import com.shipmentplatform.yourapp.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@Tag(name = "Notifications", description = "Retrieve user-specific shipment tracking updates and exception alerts")
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(
            summary = "Get authenticated user's notifications feed",
            description = "Returns paginated notifications belonging exclusively to the currently authenticated user, optionally filtered to unread notifications only."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Notifications retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<NotificationResponse>>> getNotifications(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit
    ) {
        PagedResponse<NotificationResponse> notifications =
                notificationService.getNotificationsForUser(currentUser, unreadOnly, page, limit);
        return ResponseEntity.ok(ApiResponse.ok("Notifications retrieved successfully", notifications));
    }
}
