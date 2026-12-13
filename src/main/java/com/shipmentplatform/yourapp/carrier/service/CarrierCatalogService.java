package com.shipmentplatform.yourapp.carrier.service;

import com.shipmentplatform.yourapp.carrier.dto.AddCarrierServiceRequest;
import com.shipmentplatform.yourapp.carrier.dto.CarrierResponse;
import com.shipmentplatform.yourapp.carrier.dto.CarrierServiceResponse;
import com.shipmentplatform.yourapp.carrier.exception.CarrierNotFoundException;
import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import com.shipmentplatform.yourapp.pattern.factory.CarrierAdapterFactory;
import com.shipmentplatform.yourapp.carrier.repository.CarrierServiceRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/** A "carrier" is the set of CarrierService documents sharing a carrierCode. */
@Service
public class CarrierCatalogService {

    public record UpsertResult(CarrierServiceResponse service, boolean created) {}

    private final CarrierServiceRepository repository;
    private final CarrierAdapterFactory adapterFactory;

    public CarrierCatalogService(CarrierServiceRepository repository, CarrierAdapterFactory adapterFactory) {
        this.repository = repository;
        this.adapterFactory = adapterFactory;
    }

    public List<CarrierResponse> listCarriers(boolean activeOnly) {
        List<CarrierService> docs = activeOnly ? repository.findByActiveTrue() : repository.findAll();
        Map<String, List<CarrierService>> byCarrier = docs.stream()
                .collect(Collectors.groupingBy(CarrierService::getCarrierCode, LinkedHashMap::new, Collectors.toList()));

        return byCarrier.values().stream().map(list -> new CarrierResponse(
                list.get(0).getCarrierCode(),
                list.get(0).getCarrierName(),
                list.stream()
                        .sorted(Comparator.comparingInt(CarrierService::getEstimatedDeliveryDays))
                        .map(this::toServiceResponse).toList())).toList();
    }

    public UpsertResult addOrUpdateService(String carrierCode, AddCarrierServiceRequest req) {
        List<CarrierService> existingForCarrier = repository.findAllByCarrierCodeIgnoreCase(carrierCode);
        if (existingForCarrier.isEmpty()) throw new CarrierNotFoundException(carrierCode);
        CarrierService sibling = existingForCarrier.get(0);
        // A catalog entry is useless without an adapter able to price/label it.
        adapterFactory.getAdapter(sibling.getCarrierCode());

        CarrierService s = repository
                .findByCarrierCodeIgnoreCaseAndServiceCodeIgnoreCase(carrierCode, req.serviceCode())
                .orElse(null);
        boolean created = s == null;
        if (created) {
            s = new CarrierService();
            s.setCarrierCode(sibling.getCarrierCode());
            s.setCarrierName(sibling.getCarrierName());
        }
        s.setServiceCode(req.serviceCode().toUpperCase());
        s.setServiceTier(req.name());
        s.setBaseRate(req.baseRate());
        s.setPerKgRate(req.perKgRate());
        s.setPerKmRate(req.perKmRate());
        s.setMaxWeightKg(req.maxWeightKg());
        s.setEstimatedDeliveryDays(req.estimatedDays());
        s.setActive(true);
        return new UpsertResult(toServiceResponse(repository.save(s)), created);
    }

    private CarrierServiceResponse toServiceResponse(CarrierService s) {
        return new CarrierServiceResponse(s.getServiceCode(), s.getServiceTier(), s.getMaxWeightKg());
    }
}
