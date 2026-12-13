package com.shipmentplatform.yourapp.pattern.command;

import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.common.exception.ConflictException;
import com.shipmentplatform.yourapp.common.sequence.SequenceGeneratorService;
import com.shipmentplatform.yourapp.shipment.integration.AddressGateway;
import com.shipmentplatform.yourapp.shipment.integration.AddressInfo;
import com.shipmentplatform.yourapp.shipment.integration.CarrierPickupRuleGateway;
import com.shipmentplatform.yourapp.shipment.integration.ShipmentGateway;
import com.shipmentplatform.yourapp.pickup.model.Pickup;
import com.shipmentplatform.yourapp.pickup.model.enums.PickupStatus;
import com.shipmentplatform.yourapp.pickup.repository.PickupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class PickupDispatchReceiver {

    private final PickupRepository pickupRepository;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final AddressGateway addressGateway;
    private final ShipmentGateway shipmentGateway;
    private final CarrierPickupRuleGateway carrierPickupRuleGateway;

    public Pickup schedulePickup(Long warehouseAddressId,
                                 String carrierCode,
                                 LocalDate scheduledDate,
                                 LocalTime start,
                                 LocalTime end,
                                 List<Long> shipmentIds,
                                 Long requestedByUserId) {
        validateTimeWindow(start, end);

        AddressInfo warehouse = addressGateway.getAddressById(warehouseAddressId);
        List<ShipmentGateway.ShipmentDetails> shipments = shipmentGateway.findAllByIds(shipmentIds);

        if (shipments.size() != shipmentIds.size()) {
            throw new BadRequestException("One or more shipmentIds could not be found");
        }

        boolean carrierMismatch = shipments.stream()
                .anyMatch(s -> s.carrierCode() != null && !s.carrierCode().equalsIgnoreCase(carrierCode));
        if (carrierMismatch) {
            throw new BadRequestException("All shipments in a pickup must belong to carrier: " + carrierCode);
        }

        double totalBatchWeightKg = shipments.stream()
                .mapToDouble(s -> s.totalWeightKg() != null ? s.totalWeightKg().doubleValue() : 0.0)
                .sum();

        carrierPickupRuleGateway.validatePickupConstraints(carrierCode, warehouse, totalBatchWeightKg);

        Instant now = Instant.now();
        Pickup pickup = Pickup.builder()
                .pickupId(sequenceGeneratorService.generateSequence(Pickup.SEQUENCE_NAME))
                .warehouseAddressId(warehouseAddressId)
                .carrierCode(carrierCode.toUpperCase())
                .scheduledDate(scheduledDate)
                .timeWindowStart(start)
                .timeWindowEnd(end)
                .shipmentIds(shipmentIds)
                .totalBatchWeightKg(Math.round(totalBatchWeightKg * 100.0) / 100.0)
                .status(PickupStatus.CONFIRMED)
                .requestedByUserId(requestedByUserId)
                .createdAt(now)
                .updatedAt(now)
                .build();

        Pickup saved = pickupRepository.save(pickup);
        shipmentGateway.markPickupScheduled(shipmentIds);
        return saved;
    }

    public Pickup reschedulePickup(Pickup pickup,
                                   LocalDate newDate,
                                   LocalTime newStart,
                                   LocalTime newEnd,
                                   String reason) {
        ensureModifiable(pickup, "reschedule");
        validateTimeWindow(newStart, newEnd);

        pickup.setScheduledDate(newDate);
        pickup.setTimeWindowStart(newStart);
        pickup.setTimeWindowEnd(newEnd);
        pickup.setStatus(PickupStatus.RESCHEDULED);
        pickup.setLastReason(reason);
        pickup.setUpdatedAt(Instant.now());

        return pickupRepository.save(pickup);
    }

    public Pickup cancelPickup(Pickup pickup, String reason) {
        ensureModifiable(pickup, "cancel");

        pickup.setStatus(PickupStatus.CANCELLED);
        pickup.setLastReason(reason);
        pickup.setUpdatedAt(Instant.now());

        Pickup saved = pickupRepository.save(pickup);
        shipmentGateway.releasePickupScheduled(pickup.getShipmentIds());
        return saved;
    }

    public Pickup restorePickupState(Pickup pickup,
                                     PickupStatus previousStatus,
                                     LocalDate previousDate,
                                     LocalTime previousStart,
                                     LocalTime previousEnd,
                                     String reason,
                                     boolean reattachShipments) {
        pickup.setStatus(previousStatus);
        if (previousDate != null) pickup.setScheduledDate(previousDate);
        if (previousStart != null) pickup.setTimeWindowStart(previousStart);
        if (previousEnd != null) pickup.setTimeWindowEnd(previousEnd);
        pickup.setLastReason(reason);
        pickup.setUpdatedAt(Instant.now());

        Pickup saved = pickupRepository.save(pickup);
        if (reattachShipments) {
            shipmentGateway.markPickupScheduled(pickup.getShipmentIds());
        }
        return saved;
    }

    private void ensureModifiable(Pickup pickup, String operation) {
        if (pickup.getStatus() == PickupStatus.CANCELLED || pickup.getStatus() == PickupStatus.COMPLETED) {
            throw new ConflictException("Cannot " + operation + " pickup " + pickup.getPickupId()
                    + " because its current status is " + pickup.getStatus());
        }
    }

    private void validateTimeWindow(LocalTime start, LocalTime end) {
        if (!start.isBefore(end)) {
            throw new BadRequestException("timeWindowStart (" + start + ") must be before timeWindowEnd (" + end + ")");
        }
    }
}