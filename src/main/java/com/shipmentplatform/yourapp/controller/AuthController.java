package com.shipmentplatform.yourapp.controller;

import com.shipmentplatform.yourapp.config.OpenApiConfig;
import com.shipmentplatform.yourapp.dto.request.ForgotPasswordRequest;
import com.shipmentplatform.yourapp.dto.request.GoogleLoginRequest;
import com.shipmentplatform.yourapp.dto.request.LoginRequest;
import com.shipmentplatform.yourapp.dto.request.RefreshTokenRequest;
import com.shipmentplatform.yourapp.dto.request.RegisterRequest;
import com.shipmentplatform.yourapp.dto.request.ResendVerificationRequest;
import com.shipmentplatform.yourapp.dto.request.ResetPasswordRequest;
import com.shipmentplatform.yourapp.dto.request.VerifyEmailRequest;
import com.shipmentplatform.yourapp.dto.response.ApiErrorResponse;
import com.shipmentplatform.yourapp.dto.response.ApiResponse;
import com.shipmentplatform.yourapp.dto.response.AuthResponse;
import com.shipmentplatform.yourapp.dto.response.MessageResponse;
import com.shipmentplatform.yourapp.dto.response.RegisterResponse;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import com.shipmentplatform.yourapp.service.AuthService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Public and protected authentication lifecycle endpoints")
public class AuthController {

    private final AuthService authService;

    @Operation(
            summary = "Register a new CUSTOMER or MERCHANT account",
            description = "Validates input, hashes password with BCrypt, creates an unverified user, and sends a 6-digit verification code via email."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "User registered successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error or disallowed role",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Email or phone number already registered",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("User registered successfully", response));
    }

    @Operation(
            summary = "Log in with email and password",
            description = "Verifies credentials and email verification status, returning an access token, refresh token, and user summary."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Login successful"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid credentials or unverified email",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("Login successful", response));
    }

    @Operation(
            summary = "Verify email address with 6-digit code",
            description = "Marks the account verified and issues access and refresh tokens."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Email verified successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid or expired verification code",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        AuthResponse response = authService.verifyEmail(request);
        return ResponseEntity.ok(ApiResponse.ok("Email verified successfully", response));
    }

    @Operation(
            summary = "Resend email verification code",
            description = "Generates a new 6-digit verification code if the account exists and is unverified. Always returns a generic response."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Generic confirmation message")
    })
    @PostMapping("/resend-verification")
    public ResponseEntity<ApiResponse<MessageResponse>> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request
    ) {
        MessageResponse response = authService.resendVerification(request);
        return ResponseEntity.ok(ApiResponse.ok("Verification request processed", response));
    }

    @Operation(
            summary = "Rotate refresh token and issue a new access token",
            description = "Validates the current refresh token, revokes it, and issues a fresh access/refresh token pair."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Token refreshed successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid, expired, or revoked refresh token",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refresh(request);
        return ResponseEntity.ok(ApiResponse.ok("Token refreshed successfully", response));
    }

    @Operation(
            summary = "Log out and revoke the current refresh token",
            description = "Requires a valid Bearer access token. Clears the user's stored refresh token hash.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Logged out successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<MessageResponse>> logout(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        MessageResponse response = authService.logout(currentUser.userId());
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully", response));
    }

    @Operation(
            summary = "Request a password reset email",
            description = "Generates an expiring reset token and emails a reset link if the account exists. Always returns a generic response."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Generic confirmation message")
    })
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<MessageResponse>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        MessageResponse response = authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.ok("Password reset request processed", response));
    }

    @Operation(
            summary = "Reset password using a reset token",
            description = "Validates the reset token, updates the BCrypt password hash, clears reset fields, and revokes existing refresh tokens."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Password reset successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid or expired reset token",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<MessageResponse>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        MessageResponse response = authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.ok("Password reset successfully", response));
    }

    @Operation(
            summary = "Optional Google Sign-In",
            description = "Validates a Google ID token on the server when GOOGLE_CLIENT_ID is configured and issues application JWT tokens."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Google login successful"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Google Sign-In is not configured",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid Google ID token",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/google")
    public ResponseEntity<ApiResponse<AuthResponse>> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request
    ) {
        AuthResponse response = authService.loginWithGoogle(request);
        return ResponseEntity.ok(ApiResponse.ok("Google login successful", response));
    }
}
