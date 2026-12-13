package com.shipmentplatform.yourapp.auth.dto;

import com.shipmentplatform.yourapp.auth.model.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @Schema(example = "Omar Ahmed")
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @Schema(example = "omar@store.com")
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,

        @Schema(example = "Password123!")
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        String password,

        @Schema(example = "MERCHANT", description = "Allowed values for public registration: CUSTOMER or MERCHANT")
        Role role,

        @Schema(example = "Nile Gadgets")
        @Size(max = 120, message = "Company name must not exceed 120 characters")
        String companyName,

        @Schema(example = "+201001234567")
        @Pattern(
                regexp = "^\\+?[1-9]\\d{7,14}$",
                message = "Phone number must be a valid E.164 number (8 to 15 digits, optional leading +)"
        )
        String phoneNumber
) {
}
