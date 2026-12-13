package com.shipmentplatform.yourapp.shipment.repository;

import com.shipmentplatform.yourapp.shipment.model.Shipment;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ShipmentRepository extends MongoRepository<Shipment, Long> {

    Optional<Shipment> findByTrackingNumber(String trackingNumber);

    List<Shipment> findByShipmentIdIn(Collection<Long> shipmentIds);

    Page<Shipment> findByStatus(ShipmentStatus status, Pageable pageable);

    Page<Shipment> findByCarrierCode(String carrierCode, Pageable pageable);

    Page<Shipment> findByStatusAndCarrierCode(ShipmentStatus status, String carrierCode, Pageable pageable);

    List<Shipment> findByCreatedAtBetween(Instant from, Instant to);

    List<Shipment> findByCreatedAtBetweenAndCarrierCode(Instant from, Instant to, String carrierCode);

    List<Shipment> findByCreatedByAndCreatedAtBetween(String createdBy, Instant from, Instant to);

    List<Shipment> findByCreatedByAndCreatedAtBetweenAndCarrierCode(
            String createdBy,
            Instant from,
            Instant to,
            String carrierCode
    );
}
