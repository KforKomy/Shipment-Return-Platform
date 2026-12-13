package com.shipmentplatform.yourapp.pickup.repository;

import com.shipmentplatform.yourapp.pickup.model.PickupAuditLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PickupAuditLogRepository extends MongoRepository<PickupAuditLog, Long> {

    List<PickupAuditLog> findByPickupIdOrderByExecutedAtAsc(Long pickupId);

    Optional<PickupAuditLog> findTopByPickupIdAndUndoneFalseOrderByExecutedAtDesc(Long pickupId);
}