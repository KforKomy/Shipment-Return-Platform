package com.shipmentplatform.yourapp.pattern;

import com.shipmentplatform.yourapp.carrier.exception.CarrierNotFoundException;
import com.shipmentplatform.yourapp.address.model.Address;
import com.shipmentplatform.yourapp.pattern.factory.*;
import com.shipmentplatform.yourapp.pattern.strategy.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CarrierAdapterFactoryTest {

    private final WeightPricingStrategy w = new WeightPricingStrategy();
    private final ZoneDistanceStrategy z = new ZoneDistanceStrategy();
    private final CarrierAdapterFactory factory =
            new CarrierAdapterFactory(List.of(new DhlAdapter(w, z), new AramexAdapter(w, z)));

    private Address addr(String city, String country) {
        Address a = new Address();
        a.setCity(city);
        a.setCountry(country);
        return a;
    }

    @Test
    void resolvesAdapterByCode_caseInsensitive() {
        assertInstanceOf(DhlAdapter.class, factory.getAdapter("dhl_sim"));
        assertInstanceOf(AramexAdapter.class, factory.getAdapter("ARAMEX_SIM"));
    }

    @Test
    void unknownCarrier_throws() {
        assertThrows(CarrierNotFoundException.class, () -> factory.getAdapter("FEDEX"));
        assertFalse(factory.supports("FEDEX"));
    }

    @Test
    void adaptersEncapsulateCarrierSpecificRules() {
        CarrierAdapter dhl = factory.getAdapter("DHL_SIM");
        CarrierAdapter aramex = factory.getAdapter("ARAMEX_SIM");
        assertEquals("DHL_4X6_THERMAL", dhl.getLabelFormat());
        assertNotEquals(dhl.getLabelFormat(), aramex.getLabelFormat());
        assertEquals("CAI-DUB-04", dhl.buildRoutingCode(addr("Cairo", "EG"), addr("Dubai", "AE")));
        assertTrue(aramex.supportsPickupFrom(addr("Giza", "EG")));
        assertFalse(aramex.supportsPickupFrom(addr("Dubai", "AE")));
        assertTrue(dhl.supportsPickupFrom(addr("Dubai", "AE")));
    }

    @Test
    void volumetricWeightDiffersPerCarrier() {
        BigDecimal l = new BigDecimal("60"), wd = new BigDecimal("50"), h = new BigDecimal("40"); // 120000 cm3
        BigDecimal kg = new BigDecimal("2");
        assertEquals(0, new BigDecimal("24.000").compareTo(factory.getAdapter("DHL_SIM").chargeableWeightKg(kg, l, wd, h)));
        assertEquals(0, new BigDecimal("20.000").compareTo(factory.getAdapter("ARAMEX_SIM").chargeableWeightKg(kg, l, wd, h)));
    }
}
