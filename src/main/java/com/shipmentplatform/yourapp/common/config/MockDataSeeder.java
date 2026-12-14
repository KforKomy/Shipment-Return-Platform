package com.shipmentplatform.yourapp.common.config;

import com.shipmentplatform.yourapp.address.model.Address;
import com.shipmentplatform.yourapp.address.model.AddressType;
import com.shipmentplatform.yourapp.address.repository.AddressRepository;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.auth.repository.UserRepository;
import com.shipmentplatform.yourapp.common.sequence.SequenceGeneratorService;
import com.shipmentplatform.yourapp.notification.model.Notification;
import com.shipmentplatform.yourapp.notification.repository.NotificationRepository;
import com.shipmentplatform.yourapp.pickup.model.Pickup;
import com.shipmentplatform.yourapp.pickup.model.enums.PickupStatus;
import com.shipmentplatform.yourapp.pickup.repository.PickupRepository;
import com.shipmentplatform.yourapp.returns.model.Claim;
import com.shipmentplatform.yourapp.returns.model.ReturnRequest;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimStatus;
import com.shipmentplatform.yourapp.returns.model.enums.ClaimType;
import com.shipmentplatform.yourapp.returns.model.enums.ReturnStatus;
import com.shipmentplatform.yourapp.returns.repository.ClaimRepository;
import com.shipmentplatform.yourapp.returns.repository.ReturnRequestRepository;
import com.shipmentplatform.yourapp.shipment.model.ParcelItem;
import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import com.shipmentplatform.yourapp.shipment.repository.ShipmentRepository;
import com.shipmentplatform.yourapp.tracking.model.TrackingEventRecord;
import com.shipmentplatform.yourapp.tracking.repository.TrackingEventRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Seeds realistic mock data across all collections when run with --spring.profiles.active=seed.
 */
@Slf4j
@Component
@Profile("seed")
@RequiredArgsConstructor
public class MockDataSeeder implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "Password123!";

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final ShipmentRepository shipmentRepository;
    private final TrackingEventRecordRepository trackingEventRecordRepository;
    private final PickupRepository pickupRepository;
    private final NotificationRepository notificationRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final ClaimRepository claimRepository;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (shipmentRepository.findByTrackingNumber("TRK-DEMO-1001").isPresent()) {
            log.info("Mock data already seeded (TRK-DEMO-1001 exists); skipping.");
            return;
        }

        User merchant = ensureUser("Omar Ahmed", "merchant@demo.com", Role.MERCHANT, "Nile Gadgets", "+201001110001");
        User customer = ensureUser("Sara Hassan", "customer@demo.com", Role.CUSTOMER, null, "+201001110002");
        ensureUser("Karim Adel", "dispatcher@demo.com", Role.DISPATCHER, null, "+201001110003");
        ensureUser("System Admin", "admin@demo.com", Role.ADMIN, null, "+201001110004");

        Address senderCairo = addressRepository.save(Address.builder()
                .userId(merchant.getUserId())
                .label("Cairo Main Warehouse")
                .contactName("Omar Ahmed")
                .phone("+201001234567")
                .street("15 Tahrir St")
                .city("Cairo")
                .postalCode("11511")
                .country("EG")
                .addressType(AddressType.SENDER)
                .build());

        addressRepository.save(Address.builder()
                .userId(merchant.getUserId())
                .label("Alexandria Hub")
                .contactName("Nile Gadgets Ops")
                .phone("+201009998877")
                .street("22 Corniche Rd")
                .city("Alexandria")
                .postalCode("21500")
                .country("EG")
                .addressType(AddressType.SENDER)
                .build());

        addressRepository.save(Address.builder()
                .userId(customer.getUserId())
                .label("Home")
                .contactName("Sara Hassan")
                .phone("+201005554433")
                .street("8 Dokki Sq")
                .city("Giza")
                .postalCode("12311")
                .country("EG")
                .addressType(AddressType.RECIPIENT)
                .build());

        Instant now = Instant.now();

        Shipment s1 = saveShipment("TRK-DEMO-1001", merchant.getEmail(), "DHL_SIM", "EXPRESS_NEXT_DAY",
                ShipmentStatus.DELIVERED, new BigDecimal("2.50"), new BigDecimal("45.00"),
                List.of("INSURANCE"), now.minus(5, ChronoUnit.DAYS), now.minus(3, ChronoUnit.DAYS),
                ParcelItem.builder().description("Mechanical Keyboard").sku("KB-87").quantity(1)
                        .weightKg(new BigDecimal("2.50")).lengthCm(new BigDecimal("36")).widthCm(new BigDecimal("15"))
                        .heightCm(new BigDecimal("5")).declaredValue(new BigDecimal("180.00")).build());

        Shipment s2 = saveShipment("TRK-DEMO-1002", merchant.getEmail(), "ARAMEX_SIM", "STANDARD_GROUND",
                ShipmentStatus.IN_TRANSIT, new BigDecimal("4.00"), new BigDecimal("28.50"),
                List.of(), now.minus(2, ChronoUnit.DAYS), null,
                ParcelItem.builder().description("Wireless Mouse x4").sku("MS-04").quantity(4)
                        .weightKg(new BigDecimal("4.00")).lengthCm(new BigDecimal("25")).widthCm(new BigDecimal("20"))
                        .heightCm(new BigDecimal("12")).declaredValue(new BigDecimal("120.00")).build());

        Shipment s3 = saveShipment("TRK-DEMO-1003", merchant.getEmail(), "DHL_SIM", "EXPRESS_NEXT_DAY",
                ShipmentStatus.EXCEPTION, new BigDecimal("3.20"), new BigDecimal("62.00"),
                List.of("INSURANCE", "FRAGILE"), now.minus(3, ChronoUnit.DAYS), null,
                ParcelItem.builder().description("27-inch Monitor").sku("MN-27").quantity(1)
                        .weightKg(new BigDecimal("3.20")).lengthCm(new BigDecimal("65")).widthCm(new BigDecimal("45"))
                        .heightCm(new BigDecimal("15")).declaredValue(new BigDecimal("350.00")).build());

        Shipment s4 = saveShipment("TRK-DEMO-1004", merchant.getEmail(), "ARAMEX_SIM", "STANDARD_GROUND",
                ShipmentStatus.RETURNED, new BigDecimal("1.50"), new BigDecimal("35.00"),
                List.of("SIGNATURE"), now.minus(7, ChronoUnit.DAYS), now.minus(5, ChronoUnit.DAYS),
                ParcelItem.builder().description("USB-C Hub").sku("HB-09").quantity(1)
                        .weightKg(new BigDecimal("1.50")).lengthCm(new BigDecimal("18")).widthCm(new BigDecimal("12"))
                        .heightCm(new BigDecimal("6")).declaredValue(new BigDecimal("75.00")).build());

        Shipment s5 = saveShipment("TRK-DEMO-1005", merchant.getEmail(), "DHL_SIM", "EXPRESS_NEXT_DAY",
                ShipmentStatus.LABEL_CREATED, new BigDecimal("1.80"), new BigDecimal("19.00"),
                List.of(), now.minus(1, ChronoUnit.HOURS), null,
                ParcelItem.builder().description("Laptop Stand").sku("LS-01").quantity(1)
                        .weightKg(new BigDecimal("1.80")).lengthCm(new BigDecimal("30")).widthCm(new BigDecimal("25"))
                        .heightCm(new BigDecimal("8")).declaredValue(new BigDecimal("60.00")).build());

        // Tracking events
        saveTrackingEvent(s1, "LABEL_CREATED", null, "Cairo", "Shipment information sent to carrier", now.minus(5, ChronoUnit.DAYS));
        saveTrackingEvent(s1, "IN_TRANSIT", null, "Cairo Sorting Hub", "Departed facility", now.minus(4, ChronoUnit.DAYS));
        saveTrackingEvent(s1, "DELIVERED", null, "Giza", "Signed by recipient", now.minus(3, ChronoUnit.DAYS));

        saveTrackingEvent(s2, "LABEL_CREATED", null, "Cairo", "Label generated", now.minus(2, ChronoUnit.DAYS));
        saveTrackingEvent(s2, "IN_TRANSIT", null, "Tanta Hub", "In transit to Alexandria", now.minus(1, ChronoUnit.DAYS));

        saveTrackingEvent(s3, "LABEL_CREATED", null, "Cairo", "Label generated", now.minus(3, ChronoUnit.DAYS));
        TrackingEventRecord excEvent = saveTrackingEvent(s3, "EXCEPTION", "ADDRESS_INCOMPLETE",
                "Cairo Sorting Hub", "Recipient apartment number missing", now.minus(1, ChronoUnit.DAYS));

        saveTrackingEvent(s4, "DELIVERED", null, "Alexandria", "Delivered to recipient", now.minus(5, ChronoUnit.DAYS));
        saveTrackingEvent(s4, "RETURNED", null, "Cairo", "Returned to sender", now.minus(2, ChronoUnit.DAYS));

        // Pickup
        pickupRepository.save(Pickup.builder()
                .pickupId(sequenceGeneratorService.generateSequence(Pickup.SEQUENCE_NAME))
                .warehouseAddressId(1L)
                .carrierCode("DHL_SIM")
                .scheduledDate(LocalDate.now().plusDays(1))
                .timeWindowStart(LocalTime.of(10, 0))
                .timeWindowEnd(LocalTime.of(14, 0))
                .shipmentIds(List.of(s5.getShipmentId()))
                .totalBatchWeightKg(1.80)
                .status(PickupStatus.CONFIRMED)
                .requestedByUserId(101L)
                .createdAt(now)
                .updatedAt(now)
                .build());

        // Notifications
        notificationRepository.save(Notification.builder()
                .recipientUserId(merchant.getUserId())
                .shipmentId(s3.getShipmentId())
                .trackingNumber(s3.getTrackingNumber())
                .trackingEventId(excEvent.getId())
                .eventType("EXCEPTION")
                .subStatus("ADDRESS_INCOMPLETE")
                .title("Delivery Exception on " + s3.getTrackingNumber())
                .message("Recipient apartment number missing at Cairo Sorting Hub")
                .read(false)
                .build());

        notificationRepository.save(Notification.builder()
                .recipientUserId(merchant.getUserId())
                .shipmentId(s1.getShipmentId())
                .trackingNumber(s1.getTrackingNumber())
                .eventType("DELIVERED")
                .title("Shipment Delivered: " + s1.getTrackingNumber())
                .message("Signed by recipient in Giza")
                .read(true)
                .build());

        // Return & Claim
        returnRequestRepository.save(ReturnRequest.builder()
                .returnId(sequenceGeneratorService.generateSequence(ReturnRequest.SEQUENCE_NAME))
                .rmaNumber("RMA-DEMO-1004")
                .originalShipmentId(s4.getShipmentId())
                .requestedByUserId(102L)
                .merchantId(101L)
                .reason("DEFECTIVE")
                .comments("Port not working on arrival")
                .itemIds(List.of(1L))
                .status(ReturnStatus.APPROVED)
                .returnTrackingNumber("TRK-RET-1004")
                .eligibilityChecksPassed(List.of("DeliveredStatusHandler", "ReturnWindowHandler"))
                .createdAt(now.minus(3, ChronoUnit.DAYS))
                .build());

        claimRepository.save(Claim.builder()
                .claimId(sequenceGeneratorService.generateSequence(Claim.SEQUENCE_NAME))
                .shipmentId(s3.getShipmentId())
                .filedByUserId(101L)
                .merchantId(101L)
                .claimType(ClaimType.DAMAGED)
                .claimedAmount(new BigDecimal("120.00"))
                .description("Monitor box dented during sorting")
                .status(ClaimStatus.UNDER_REVIEW)
                .insuredCoverage(true)
                .maxPayoutEligible(new BigDecimal("350.00"))
                .createdAt(now.minus(12, ChronoUnit.HOURS))
                .build());

        log.info("Seeded demo users (password={}), addresses (sample={}), 5 shipments, tracking events, pickup, notifications, return, and claim.",
                DEMO_PASSWORD, senderCairo.getAddressId());
    }

    private User ensureUser(String fullName, String email, Role role, String companyName, String phone) {
        return userRepository.findByEmail(email).orElseGet(() -> userRepository.save(User.builder()
                .fullName(fullName)
                .email(email)
                .passwordHash(passwordEncoder.encode(DEMO_PASSWORD))
                .role(role)
                .companyName(companyName)
                .phoneNumber(phone)
                .isEmailVerified(true)
                .build()));
    }

    private Shipment saveShipment(
            String trackingNumber,
            String createdBy,
            String carrierCode,
            String serviceCode,
            ShipmentStatus status,
            BigDecimal weightKg,
            BigDecimal totalCost,
            List<String> optionalServices,
            Instant createdAt,
            Instant deliveredAt,
            ParcelItem parcel
    ) {
        return shipmentRepository.save(Shipment.builder()
                .shipmentId(sequenceGeneratorService.generateSequence(Shipment.SEQUENCE_NAME))
                .trackingNumber(trackingNumber)
                .createdBy(createdBy)
                .senderAddressId(1L)
                .recipientAddressId(2L)
                .carrierCode(carrierCode)
                .serviceCode(serviceCode)
                .status(status)
                .optionalServices(optionalServices)
                .totalWeightKg(weightKg)
                .totalDeclaredValue(parcel.getDeclaredValue())
                .baseCost(new BigDecimal("15.00"))
                .weightAndDistanceCost(totalCost.subtract(new BigDecimal("15.00")))
                .optionalServicesCost(BigDecimal.ZERO)
                .totalCost(totalCost)
                .currency("USD")
                .parcels(List.of(parcel))
                .createdAt(createdAt)
                .updatedAt(createdAt)
                .deliveredAt(deliveredAt)
                .build());
    }

    private TrackingEventRecord saveTrackingEvent(
            Shipment shipment,
            String eventType,
            String subStatus,
            String location,
            String description,
            Instant timestamp
    ) {
        return trackingEventRecordRepository.save(TrackingEventRecord.builder()
                .shipmentId(shipment.getShipmentId())
                .trackingNumber(shipment.getTrackingNumber())
                .eventType(eventType)
                .subStatus(subStatus)
                .location(location)
                .description(description)
                .eventTimestamp(timestamp)
                .build());
    }
}
