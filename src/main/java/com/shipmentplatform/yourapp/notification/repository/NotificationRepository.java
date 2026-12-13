package com.shipmentplatform.yourapp.notification.repository;

import com.shipmentplatform.yourapp.notification.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    Page<Notification> findByRecipientUserId(String recipientUserId, Pageable pageable);

    Page<Notification> findByRecipientUserIdAndReadFalse(String recipientUserId, Pageable pageable);
}
