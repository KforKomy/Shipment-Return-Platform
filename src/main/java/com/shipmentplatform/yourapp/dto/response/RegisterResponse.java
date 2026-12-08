package com.shipmentplatform.yourapp.dto.response;

import com.shipmentplatform.yourapp.model.Role;

public record RegisterResponse(
        String userId,
        String email,
        Role role
) {
}
