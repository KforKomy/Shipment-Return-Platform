package com.shipmentplatform.yourapp.repository;

import com.shipmentplatform.yourapp.model.CarrierService;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CarrierServiceRepository extends MongoRepository<CarrierService, String> {

    Optional<CarrierService> findByCarrierCode(String carrierCode);

    List<CarrierService> findByActiveTrue();
}
