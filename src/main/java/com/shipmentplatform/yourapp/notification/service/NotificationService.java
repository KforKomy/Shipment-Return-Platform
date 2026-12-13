package com.shipmentplatform.yourapp.notification.service;

import com.shipmentplatform.yourapp.common.PagedResponse;
import com.shipmentplatform.yourapp.notification.dto.NotificationResponse;
import com.shipmentplatform.yourapp.common.web.UnauthorizedException;
import com.shipmentplatform.yourapp.notification.model.Notification;
import com.shipmentplatform.yourapp.notification.repository.NotificationRepository;
import com.shipmentplatform.yourapp.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public PagedResponse<NotificationResponse> getNotificationsForUser(
            AuthenticatedUser currentUser,
            boolean unreadOnly,
            int page,
            int limit
    ) {
        if (currentUser == null || currentUser.userId() == null || currentUser.userId().isBlank()) {
            throw new UnauthorizedException("Valid authenticated user is required");
        }

        int safePage = Math.max(0, page);
        int safeLimit = limit <= 0 ? 10 : Math.min(limit, 100);
        Pageable pageable = PageRequest.of(safePage, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Notification> notificationsPage = unreadOnly
                ? notificationRepository.findByRecipientUserIdAndReadFalse(currentUser.userId(), pageable)
                : notificationRepository.findByRecipientUserId(currentUser.userId(), pageable);

        return PagedResponse.from(notificationsPage.map(NotificationResponse::from));
    }
}
