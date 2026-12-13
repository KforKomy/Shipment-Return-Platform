package com.shipmentplatform.yourapp.carrier.config;

import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import com.shipmentplatform.yourapp.carrier.repository.CarrierServiceRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Seeds the DHL / Aramex simulator catalog on first start (only when the collection is empty). */
@Component
public class CarrierDataSeeder implements ApplicationRunner {

    private final CarrierServiceRepository repository;

    public CarrierDataSeeder(CarrierServiceRepository repository) { this.repository = repository; }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) return;
        repository.saveAll(List.of(
                svc("DHL_SIM", "DHL Express Simulator", "EXPRESS_NEXT_DAY", "Next Day Air", "15.00", "3.00", "0.02", "30.0", 1),
                svc("DHL_SIM", "DHL Express Simulator", "STANDARD_GROUND", "Ground Economy", "10.00", "2.50", "0.01", "70.0", 3),
                svc("ARAMEX_SIM", "Aramex Local Simulator", "SAME_DAY", "Same Day City", "14.00", "2.00", "0.03", "15.0", 0)));
    }

    private CarrierService svc(String code, String name, String sCode, String tier,
                               String base, String kg, String km, String max, int days) {
        return CarrierService.builder()
                .carrierCode(code).carrierName(name).serviceCode(sCode).serviceTier(tier)
                .baseRate(new BigDecimal(base)).perKgRate(new BigDecimal(kg)).perKmRate(new BigDecimal(km))
                .maxWeightKg(new BigDecimal(max)).estimatedDeliveryDays(days).active(true).build();
    }
}
