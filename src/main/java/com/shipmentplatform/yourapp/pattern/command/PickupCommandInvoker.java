
package com.shipmentplatform.yourapp.pattern.command;

import com.shipmentplatform.yourapp.common.exception.ConflictException;
import com.shipmentplatform.yourapp.common.sequence.SequenceGeneratorService;
import com.shipmentplatform.yourapp.pickup.model.Pickup;
import com.shipmentplatform.yourapp.pickup.model.PickupAuditLog;
import com.shipmentplatform.yourapp.pickup.repository.PickupAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class PickupCommandInvoker {

    private final PickupAuditLogRepository auditLogRepository;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final PickupDispatchReceiver receiver;

    public Pickup invoke(DispatchCommand command, String executedBy) {
        Pickup result = command.execute();
        Pickup before = command.getBeforeSnapshot();

        PickupAuditLog logEntry = PickupAuditLog.builder()
                .commandId(sequenceGeneratorService.generateSequence(PickupAuditLog.SEQUENCE_NAME))
                .pickupId(result.getPickupId())
                .action(command.getActionName())
                .executedBy(executedBy)
                .executedAt(Instant.now())
                .details(command.getDetails())
                .undone(false)
                .previousStatus(before != null ? before.getStatus() : null)
                .previousScheduledDate(before != null ? before.getScheduledDate() : null)
                .previousTimeWindowStart(before != null ? before.getTimeWindowStart() : null)
                .previousTimeWindowEnd(before != null ? before.getTimeWindowEnd() : null)
                .build();

        auditLogRepository.save(logEntry);
        return result;
    }

    public Pickup undoLastCommand(Pickup pickup, String executedBy) {
        PickupAuditLog lastLog = auditLogRepository
                .findTopByPickupIdAndUndoneFalseOrderByExecutedAtDesc(pickup.getPickupId())
                .orElseThrow(() -> new ConflictException(
                        "No active command available to undo for pickup " + pickup.getPickupId()));

        DispatchCommand commandToUndo = reconstructCommand(lastLog, pickup);
        Pickup restored = commandToUndo.undo();

        lastLog.setUndone(true);
        auditLogRepository.save(lastLog);

        PickupAuditLog undoAuditEntry = PickupAuditLog.builder()
                .commandId(sequenceGeneratorService.generateSequence(PickupAuditLog.SEQUENCE_NAME))
                .pickupId(pickup.getPickupId())
                .action("UNDO_" + lastLog.getAction())
                .executedBy(executedBy)
                .executedAt(Instant.now())
                .details("Undid command #" + lastLog.getCommandId() + " (" + lastLog.getAction() + ")")
                .undone(true) // Undo entries themselves are not re-undone by this flow
                .build();

        auditLogRepository.save(undoAuditEntry);
        return restored;
    }

    private DispatchCommand reconstructCommand(PickupAuditLog log, Pickup pickup) {
        return switch (log.getAction()) {
            case "SCHEDULE_PICKUP" -> new SchedulePickupCommand(receiver, pickup);
            case "RESCHEDULE_PICKUP" -> new ReschedulePickupCommand(
                    receiver,
                    pickup,
                    log.getPreviousStatus(),
                    log.getPreviousScheduledDate(),
                    log.getPreviousTimeWindowStart(),
                    log.getPreviousTimeWindowEnd()
            );
            case "CANCEL_PICKUP" -> new CancelPickupCommand(receiver, pickup, log.getPreviousStatus());
            default -> throw new ConflictException("Command action cannot be undone: " + log.getAction());
        };
    }
}