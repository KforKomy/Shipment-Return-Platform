package com.shipmentplatform.yourapp.pickup.service;

import com.shipmentplatform.yourapp.common.dto.PagedResponse;
import com.shipmentplatform.yourapp.common.exception.ResourceNotFoundException;
import com.shipmentplatform.yourapp.pickup.dto.CancelPickupRequest;
import com.shipmentplatform.yourapp.pickup.dto.ReschedulePickupRequest;
import com.shipmentplatform.yourapp.pickup.dto.SchedulePickupRequest;
import com.shipmentplatform.yourapp.pickup.dto.PickupAuditLogResponse;
import com.shipmentplatform.yourapp.pickup.dto.PickupResponse;
import com.shipmentplatform.yourapp.pickup.model.Pickup;
import com.shipmentplatform.yourapp.pickup.model.enums.PickupStatus;
import com.shipmentplatform.yourapp.pattern.command.*;
import com.shipmentplatform.yourapp.pickup.repository.PickupAuditLogRepository;
import com.shipmentplatform.yourapp.pickup.repository.PickupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PickupService {

    private final PickupRepository pickupRepository;
    private final PickupAuditLogRepository auditLogRepository;
    private final PickupCommandInvoker commandInvoker;
    private final PickupDispatchReceiver receiver;
    private final MongoTemplate mongoTemplate;

    public PickupResponse schedulePickup(SchedulePickupRequest request, Long userId, String executedBy) {
        DispatchCommand command = new SchedulePickupCommand(receiver, request, userId);
        Pickup saved = commandInvoker.invoke(command, executedBy);
        return PickupResponse.from(saved);
    }

    public PagedResponse<PickupResponse> listPickups(PickupStatus status,
                                                     String carrierCode,
                                                     LocalDate scheduledDate,
                                                     int page,
                                                     int limit) {
        List<Criteria> criteriaList = new ArrayList<>();
        if (status != null) {
            criteriaList.add(Criteria.where("status").is(status));
        }
        if (carrierCode != null && !carrierCode.isBlank()) {
            criteriaList.add(Criteria.where("carrierCode").is(carrierCode.trim().toUpperCase()));
        }
        if (scheduledDate != null) {
            criteriaList.add(Criteria.where("scheduledDate").is(scheduledDate));
        }

        Query query = new Query();
        if (!criteriaList.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteriaList));
        }

        long totalElements = mongoTemplate.count(query, Pickup.class);

        Pageable pageable = PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        query.with(pageable);

        List<PickupResponse> items = mongoTemplate.find(query, Pickup.class)
                .stream()
                .map(PickupResponse::from)
                .toList();

        int totalPages = (int) Math.ceil((double) totalElements / limit);

        return PagedResponse.<PickupResponse>builder()
                .items(items)
                .page(page)
                .limit(limit)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .build();
    }

    public PickupResponse reschedulePickup(Long pickupId, ReschedulePickupRequest request, String executedBy) {
        Pickup pickup = findPickupOrThrow(pickupId);
        DispatchCommand command = new ReschedulePickupCommand(receiver, pickup, request);
        Pickup updated = commandInvoker.invoke(command, executedBy);
        return PickupResponse.from(updated);
    }

    public PickupResponse cancelPickup(Long pickupId, CancelPickupRequest request, String executedBy) {
        Pickup pickup = findPickupOrThrow(pickupId);
        DispatchCommand command = new CancelPickupCommand(receiver, pickup, request);
        Pickup cancelled = commandInvoker.invoke(command, executedBy);
        return PickupResponse.from(cancelled);
    }

    public PickupResponse undoLastOperation(Long pickupId, String executedBy) {
        Pickup pickup = findPickupOrThrow(pickupId);
        Pickup restored = commandInvoker.undoLastCommand(pickup, executedBy);
        return PickupResponse.from(restored);
    }

    public List<PickupAuditLogResponse> getAuditLog(Long pickupId) {
        findPickupOrThrow(pickupId);
        return auditLogRepository.findByPickupIdOrderByExecutedAtAsc(pickupId)
                .stream()
                .map(PickupAuditLogResponse::from)
                .toList();
    }

    private Pickup findPickupOrThrow(Long pickupId) {
        return pickupRepository.findById(pickupId)
                .orElseThrow(() -> new ResourceNotFoundException("Pickup not found with id: " + pickupId));
    }
}