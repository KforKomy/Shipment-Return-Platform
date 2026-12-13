package com.shipmentplatform.yourapp.pattern.observer;

import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.auth.repository.UserRepository;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class NotificationRecipientResolver {

    private final UserRepository userRepository;

    public record Recipient(String userId, String email) {
        public boolean hasUserId() {
            return userId != null && !userId.isBlank();
        }

        public boolean hasEmail() {
            return email != null && !email.isBlank();
        }
    }

    public List<Recipient> resolveRecipients(Shipment shipment, TrackingEvent event) {
        List<Recipient> recipients = new ArrayList<>();

        if (hasText(event.getMerchantUserId()) || hasText(event.getMerchantEmail())) {
            addRecipient(recipients, resolveUser(event.getMerchantUserId(), event.getMerchantEmail()));
        } else if (hasText(shipment.getCreatedBy())) {
            String createdBy = shipment.getCreatedBy().trim();
            addRecipient(recipients, createdBy.contains("@")
                    ? resolveUser(null, createdBy)
                    : resolveUser(createdBy, null));
        } else if (shipment.getMerchantId() != null) {
            addRecipient(recipients, resolveUser(String.valueOf(shipment.getMerchantId()), null));
        }

        if (hasText(event.getCustomerUserId()) || hasText(event.getCustomerEmail())) {
            addRecipient(recipients, resolveUser(event.getCustomerUserId(), event.getCustomerEmail()));
        }

        return List.copyOf(recipients);
    }

    private Recipient resolveUser(String userIdHint, String emailHint) {
        String userId = hasText(userIdHint) ? userIdHint.trim() : null;
        String email = hasText(emailHint) ? emailHint.trim().toLowerCase(Locale.ROOT) : null;

        if (userId != null && email == null) {
            Optional<User> user = userRepository.findById(userId);
            if (user.isPresent() && hasText(user.get().getEmail())) {
                email = user.get().getEmail().trim().toLowerCase(Locale.ROOT);
            }
        } else if (userId == null && email != null) {
            Optional<User> user = userRepository.findByEmail(email);
            if (user.isPresent()) {
                userId = user.get().getUserId();
            }
        }

        return new Recipient(userId, email);
    }

    private void addRecipient(List<Recipient> recipients, Recipient candidate) {
        if (!candidate.hasUserId() && !candidate.hasEmail()) {
            return;
        }
        boolean alreadyAdded = recipients.stream().anyMatch(existing ->
                (candidate.hasUserId() && candidate.userId().equals(existing.userId()))
                        || (candidate.hasEmail() && candidate.email().equalsIgnoreCase(existing.email())));
        if (!alreadyAdded) {
            recipients.add(candidate);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
