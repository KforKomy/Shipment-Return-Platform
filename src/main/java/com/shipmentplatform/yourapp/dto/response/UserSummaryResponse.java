package com.shipmentplatform.yourapp.dto.response;

import com.shipmentplatform.yourapp.model.Role;

public record UserSummaryResponse(
        String id,
        String fullName,
        Role role,
        String email
) {
}
