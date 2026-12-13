package com.shipmentplatform.yourapp.pattern.command;

import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.common.exception.ConflictException;
import com.shipmentplatform.yourapp.common.sequence.SequenceGeneratorService;
import com.shipmentplatform.yourapp.pickup.dto.CancelPickupRequest;
import com.shipmentplatform.yourapp.pickup.dto.ReschedulePickupRequest;
import com.shipmentplatform.yourapp.pickup.dto.SchedulePickupRequest;
import com.shipmentplatform.yourapp.shipment.integration.AddressGateway;
import com.shipmentplatform.yourapp.shipment.integration.CarrierPickupRuleGateway;
import com.shipmentplatform.yourapp.shipment.integration.ShipmentGateway;
import com.shipmentplatform.yourapp.shipment.integration.StubIntegrationGateways;
import com.shipmentplatform.yourapp.pickup.model.Pickup;
import com.shipmentplatform.yourapp.pickup.model.PickupAuditLog;
import com.shipmentplatform.yourapp.pickup.model.enums.PickupStatus;
import com.shipmentplatform.yourapp.pickup.repository.PickupAuditLogRepository;
import com.shipmentplatform.yourapp.pickup.repository.PickupRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PickupCommandPatternTest {

    @Mock
    private PickupRepository pickupRepository;

    @Mock
    private PickupAuditLogRepository auditLogRepository;

    @Mock
    private SequenceGeneratorService sequenceGeneratorService;

    @Mock
    private ShipmentGateway shipmentGateway;

    private AddressGateway addressGateway;
    private CarrierPickupRuleGateway carrierPickupRuleGateway;
    private PickupDispatchReceiver receiver;
    private PickupCommandInvoker invoker;

    @BeforeEach
    void setUp() {
        StubIntegrationGateways stub = new StubIntegrationGateways();
        addressGateway = stub;
        carrierPickupRuleGateway = stub;
        receiver = new PickupDispatchReceiver(
                pickupRepository,
                sequenceGeneratorService,
                addressGateway,
                shipmentGateway,
                carrierPickupRuleGateway
        );
        invoker = new PickupCommandInvoker(auditLogRepository, sequenceGeneratorService, receiver);
    }

    @Test
    void schedulePickupCommand_shouldPersistPickupAndAuditLog() {
        when(sequenceGeneratorService.generateSequence(Pickup.SEQUENCE_NAME)).thenReturn(301L);
        when(sequenceGeneratorService.generateSequence(PickupAuditLog.SEQUENCE_NAME)).thenReturn(1L);
        when(shipmentGateway.findAllByIds(List.of(5001L, 5002L))).thenReturn(List.of(
                new ShipmentGateway.ShipmentDetails(5001L, null, null, "DHL_SIM", null, null, null, false, List.of(), null, new BigDecimal("6.0")),
                new ShipmentGateway.ShipmentDetails(5002L, null, null, "DHL_SIM", null, null, null, false, List.of(), null, new BigDecimal("6.4"))
        ));
        when(pickupRepository.save(any(Pickup.class))).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.save(any(PickupAuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        SchedulePickupRequest request = SchedulePickupRequest.builder()
                .warehouseAddressId(12L)
                .carrierCode("DHL_SIM")
                .scheduledDate(LocalDate.of(2026, 12, 10))
                .timeWindowStart(LocalTime.of(9, 0))
                .timeWindowEnd(LocalTime.of(13, 0))
                .shipmentIds(List.of(5001L, 5002L))
                .build();

        DispatchCommand command = new SchedulePickupCommand(receiver, request, 101L);
        Pickup result = invoker.invoke(command, "dispatcher@platform.com");

        assertThat(result.getPickupId()).isEqualTo(301L);
        assertThat(result.getStatus()).isEqualTo(PickupStatus.CONFIRMED);
        assertThat(result.getTotalBatchWeightKg()).isEqualTo(12.4);

        verify(shipmentGateway).markPickupScheduled(List.of(5001L, 5002L));

        ArgumentCaptor<PickupAuditLog> logCaptor = ArgumentCaptor.forClass(PickupAuditLog.class);
        verify(auditLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getAction()).isEqualTo("SCHEDULE_PICKUP");
        assertThat(logCaptor.getValue().getExecutedBy()).isEqualTo("dispatcher@platform.com");
    }

    @Test
    void schedulePickupCommand_shouldFailWhenBatchWeightExceedsCarrierCapacity() {
        when(shipmentGateway.findAllByIds(List.of(5001L))).thenReturn(List.of(
                new ShipmentGateway.ShipmentDetails(5001L, null, null, "ARAMEX_SIM", null, null, null, false, List.of(), null, new BigDecimal("300.0"))
        ));

        SchedulePickupRequest request = SchedulePickupRequest.builder()
                .warehouseAddressId(12L)
                .carrierCode("ARAMEX_SIM")
                .scheduledDate(LocalDate.of(2026, 12, 10))
                .timeWindowStart(LocalTime.of(9, 0))
                .timeWindowEnd(LocalTime.of(13, 0))
                .shipmentIds(List.of(5001L))
                .build();

        DispatchCommand command = new SchedulePickupCommand(receiver, request, 101L);

        assertThatThrownBy(() -> invoker.invoke(command, "dispatcher@platform.com"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("vehicle capacity");

        verify(pickupRepository, never()).save(any());
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void rescheduleAndUndo_shouldRestorePreviousScheduleAndStatus() {
        Pickup existing = Pickup.builder()
                .pickupId(301L)
                .carrierCode("DHL_SIM")
                .scheduledDate(LocalDate.of(2026, 12, 10))
                .timeWindowStart(LocalTime.of(9, 0))
                .timeWindowEnd(LocalTime.of(13, 0))
                .shipmentIds(List.of(5001L))
                .status(PickupStatus.CONFIRMED)
                .build();

        when(sequenceGeneratorService.generateSequence(PickupAuditLog.SEQUENCE_NAME)).thenReturn(2L, 3L);
        when(pickupRepository.save(any(Pickup.class))).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.save(any(PickupAuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        ReschedulePickupRequest rescheduleReq = ReschedulePickupRequest.builder()
                .newDate(LocalDate.of(2026, 12, 12))
                .newTimeWindowStart(LocalTime.of(14, 0))
                .newTimeWindowEnd(LocalTime.of(17, 0))
                .reason("Loading dock maintenance")
                .build();

        Pickup rescheduled = invoker.invoke(
                new ReschedulePickupCommand(receiver, existing, rescheduleReq),
                "dispatcher@platform.com"
        );

        assertThat(rescheduled.getStatus()).isEqualTo(PickupStatus.RESCHEDULED);
        assertThat(rescheduled.getScheduledDate()).isEqualTo(LocalDate.of(2026, 12, 12));

        // Simulate reading that persisted audit log back from MongoDB for undo()
        PickupAuditLog savedLog = PickupAuditLog.builder()
                .commandId(2L)
                .pickupId(301L)
                .action("RESCHEDULE_PICKUP")
                .executedAt(Instant.now())
                .undone(false)
                .previousStatus(PickupStatus.CONFIRMED)
                .previousScheduledDate(LocalDate.of(2026, 12, 10))
                .previousTimeWindowStart(LocalTime.of(9, 0))
                .previousTimeWindowEnd(LocalTime.of(13, 0))
                .build();

        when(auditLogRepository.findTopByPickupIdAndUndoneFalseOrderByExecutedAtDesc(301L))
                .thenReturn(Optional.of(savedLog));

        Pickup restored = invoker.undoLastCommand(rescheduled, "dispatcher@platform.com");

        assertThat(restored.getStatus()).isEqualTo(PickupStatus.CONFIRMED);
        assertThat(restored.getScheduledDate()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(restored.getTimeWindowStart()).isEqualTo(LocalTime.of(9, 0));
        assertThat(savedLog.isUndone()).isTrue();
    }

    @Test
    void cancelPickupCommand_shouldReleaseShipmentsAndBlockFurtherModifications() {
        Pickup existing = Pickup.builder()
                .pickupId(301L)
                .carrierCode("DHL_SIM")
                .shipmentIds(List.of(5001L))
                .status(PickupStatus.CONFIRMED)
                .build();

        when(sequenceGeneratorService.generateSequence(PickupAuditLog.SEQUENCE_NAME)).thenReturn(4L);
        when(pickupRepository.save(any(Pickup.class))).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.save(any(PickupAuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        Pickup cancelled = invoker.invoke(
                new CancelPickupCommand(receiver, existing, new CancelPickupRequest("Batch delayed")),
                "dispatcher@platform.com"
        );

        assertThat(cancelled.getStatus()).isEqualTo(PickupStatus.CANCELLED);
        verify(shipmentGateway).releasePickupScheduled(List.of(5001L));

        assertThatThrownBy(() -> invoker.invoke(
                new CancelPickupCommand(receiver, cancelled, new CancelPickupRequest("Duplicate")),
                "dispatcher@platform.com"
        )).isInstanceOf(ConflictException.class);
    }
}