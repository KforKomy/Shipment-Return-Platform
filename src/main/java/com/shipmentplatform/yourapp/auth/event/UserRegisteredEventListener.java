package com.shipmentplatform.yourapp.auth.event;

import com.shipmentplatform.yourapp.auth.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Observer Pattern (Listener): Listens for UserRegisteredEvent published by AuthService
 * and reacts by delegating verification email delivery to EmailService.
 */
@Component
@RequiredArgsConstructor
public class UserRegisteredEventListener {

    private final EmailService emailService;

    @EventListener
    public void onUserRegistered(UserRegisteredEvent event) {
        emailService.sendVerificationEmail(event.email(), event.fullName(), event.verificationCode());
    }
}
