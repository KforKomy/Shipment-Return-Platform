package com.shipmentplatform.yourapp.repository;

import com.shipmentplatform.yourapp.model.Pickup;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PickupRepository extends MongoRepository<Pickup, Long> {
}