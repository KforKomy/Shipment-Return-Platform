package com.shipmentplatform.yourapp.security;

import com.shipmentplatform.yourapp.auth.model.Role;

public record AuthenticatedUser(
        String userId,
        String email,
        Role role
) {
}
