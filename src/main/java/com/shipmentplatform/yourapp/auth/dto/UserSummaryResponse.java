package com.shipmentplatform.yourapp.auth.dto;

import com.shipmentplatform.yourapp.auth.model.Role;

public record UserSummaryResponse(
        String id,
        String fullName,
        Role role,
        String email
) {
}
