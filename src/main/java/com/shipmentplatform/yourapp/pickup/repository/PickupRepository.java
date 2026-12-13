package com.shipmentplatform.yourapp.pickup.repository;

import com.shipmentplatform.yourapp.pickup.model.Pickup;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PickupRepository extends MongoRepository<Pickup, Long> {
}