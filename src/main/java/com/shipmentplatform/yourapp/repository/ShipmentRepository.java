package com.shipmentplatform.yourapp.repository;

import com.shipmentplatform.yourapp.model.Shipment;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository("omarShipmentRepository")
public interface ShipmentRepository extends MongoRepository<Shipment, String> {

    List<Shipment> findByCreatedAtBetween(Instant from, Instant to);

    List<Shipment> findByCreatedAtBetweenAndCarrierCode(Instant from, Instant to, String carrierCode);

    List<Shipment> findByUserIdAndCreatedAtBetween(String userId, Instant from, Instant to);

    List<Shipment> findByUserIdAndCreatedAtBetweenAndCarrierCode(
            String userId,
            Instant from,
            Instant to,
            String carrierCode
    );
}
