package com.shipmentplatform.yourapp.carrier.repository;

import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CarrierServiceRepository extends MongoRepository<CarrierService, String> {

    /**
     * WARNING: kept from the original, but a carrier now has several service documents, so this
     * throws IncorrectResultSizeDataAccessException. Prefer findAllByCarrierCodeIgnoreCase.
     */
    Optional<CarrierService> findByCarrierCode(String carrierCode);

    List<CarrierService> findByActiveTrue();

    // --- added for carriers / quotes ---
    List<CarrierService> findAllByCarrierCodeIgnoreCase(String carrierCode);

    Optional<CarrierService> findByCarrierCodeIgnoreCaseAndServiceCodeIgnoreCase(String carrierCode, String serviceCode);
}
