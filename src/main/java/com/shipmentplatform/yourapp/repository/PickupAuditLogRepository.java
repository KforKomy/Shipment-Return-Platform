package com.shipmentplatform.yourapp.repository;

import com.shipmentplatform.yourapp.model.PickupAuditLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PickupAuditLogRepository extends MongoRepository<PickupAuditLog, Long> {

    List<PickupAuditLog> findByPickupIdOrderByExecutedAtAsc(Long pickupId);

    Optional<PickupAuditLog> findTopByPickupIdAndUndoneFalseOrderByExecutedAtDesc(Long pickupId);
}