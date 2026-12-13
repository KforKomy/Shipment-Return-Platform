package com.shipmentplatform.yourapp.auth.event;

/**
 * Observer Pattern (Event): Published by AuthService after a user is saved or requests
 * a new verification code, decoupling account persistence from verification email delivery.
 */
public record UserRegisteredEvent(
        String userId,
        String email,
        String fullName,
        String verificationCode
) {
}
