package com.shipmentplatform.yourapp.auth.dto;

import com.shipmentplatform.yourapp.auth.model.Role;

public record RegisterResponse(
        String userId,
        String email,
        Role role
) {
}
