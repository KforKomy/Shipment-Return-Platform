package com.shipmentplatform.yourapp.dto.response;

import com.shipmentplatform.yourapp.model.Role;
import com.shipmentplatform.yourapp.model.User;

import java.time.Instant;

public record UserResponse(
        String userId,
        String fullName,
        String email,
        Role role,
        String companyName,
        String phoneNumber,
        boolean isEmailVerified,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getCompanyName(),
                user.getPhoneNumber(),
                user.isEmailVerified(),
                user.getCreatedAt()
        );
    }
}
