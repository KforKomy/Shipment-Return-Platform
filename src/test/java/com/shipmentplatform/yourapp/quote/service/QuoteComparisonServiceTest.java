package com.shipmentplatform.yourapp.quote.service;

import com.shipmentplatform.yourapp.quote.dto.QuoteCompareRequest;
import com.shipmentplatform.yourapp.quote.dto.QuoteCompareRequest.*;
import com.shipmentplatform.yourapp.quote.dto.QuoteCompareResponse;
import com.shipmentplatform.yourapp.carrier.exception.InvalidCarrierSelectionException;
import com.shipmentplatform.yourapp.address.model.*;
import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import com.shipmentplatform.yourapp.quote.model.QuoteSession;
import com.shipmentplatform.yourapp.carrier.repository.CarrierServiceRepository;
import com.shipmentplatform.yourapp.quote.repository.QuoteSessionRepository;
import com.shipmentplatform.yourapp.pattern.decorator.RateDecoratorService;
import com.shipmentplatform.yourapp.pattern.factory.*;
import com.shipmentplatform.yourapp.pattern.strategy.*;
import com.shipmentplatform.yourapp.address.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class QuoteComparisonServiceTest {

    private CarrierServiceRepository catalog;
    private AddressRepository addresses;
    private QuoteSessionRepository sessions;
    private QuoteComparisonService service;

    @BeforeEach
    void setUp() {
        catalog = mock(CarrierServiceRepository.class);
        addresses = mock(AddressRepository.class);
        sessions = mock(QuoteSessionRepository.class);
        WeightPricingStrategy w = new WeightPricingStrategy();
        ZoneDistanceStrategy z = new ZoneDistanceStrategy();
        CarrierAdapterFactory factory = new CarrierAdapterFactory(List.of(new DhlAdapter(w, z), new AramexAdapter(w, z)));
        service = new QuoteComparisonService(catalog, addresses, factory, new RateDecoratorService(), sessions);

        when(addresses.findById("a12")).thenReturn(Optional.of(Address.builder().city("Cairo").country("EG").build()));
        when(addresses.findById("a45")).thenReturn(Optional.of(Address.builder().city("Giza").country("EG").build()));

        when(catalog.findAllByCarrierCodeIgnoreCase("DHL_SIM")).thenReturn(List.of(
                svc("DHL_SIM", "DHL Express Simulator", "EXPRESS_NEXT_DAY", "Next Day Air", "15", "3", "0.02", "30", 1),
                svc("DHL_SIM", "DHL Express Simulator", "STANDARD_GROUND", "Ground Economy", "10", "2.5", "0.01", "70", 3)));
        when(catalog.findAllByCarrierCodeIgnoreCase("ARAMEX_SIM")).thenReturn(List.of(
                svc("ARAMEX_SIM", "Aramex Local Simulator", "SAME_DAY", "Same Day City", "14", "2", "0.03", "15", 0)));
        when(catalog.findAllByCarrierCodeIgnoreCase("FEDEX")).thenReturn(List.of());
        when(sessions.save(any(QuoteSession.class))).thenAnswer(i -> i.getArgument(0));
    }

    private CarrierService svc(String code, String name, String sCode, String tier,
                               String base, String kg, String km, String max, int days) {
        return CarrierService.builder().carrierCode(code).carrierName(name).serviceCode(sCode).serviceTier(tier)
                .baseRate(new BigDecimal(base)).perKgRate(new BigDecimal(kg)).perKmRate(new BigDecimal(km))
                .maxWeightKg(new BigDecimal(max)).estimatedDeliveryDays(days).active(true).build();
    }

    private QuoteCompareRequest request(List<CarrierOption> opts, List<String> addOns, String weight) {
        return new QuoteCompareRequest("a12", "a45", new BigDecimal("220.5"),
                List.of(new PackageRequest(new BigDecimal(weight), new BigDecimal("30"), new BigDecimal("20"), new BigDecimal("15"))),
                opts, addOns);
    }

    @Test
    void quotesAreSortedByTotalPriceAscending_andPersisted() {
        QuoteCompareResponse r = service.compare(request(List.of(
                new CarrierOption("DHL_SIM", List.of("EXPRESS_NEXT_DAY", "STANDARD_GROUND")),
                new CarrierOption("ARAMEX_SIM", List.of("SAME_DAY"))), null, "2.5"), "merchant@x.com");

        assertEquals(3, r.quotes().size());
        for (int i = 1; i < r.quotes().size(); i++) {
            assertTrue(r.quotes().get(i - 1).breakdown().totalPrice()
                    .compareTo(r.quotes().get(i).breakdown().totalPrice()) <= 0);
        }
        assertTrue(r.quoteSessionId().startsWith("qt_"));
        verify(sessions).save(any(QuoteSession.class));
    }

    @Test
    void optionalServicesAreAppliedThroughYoussefsDecorators() {
        List<CarrierOption> opt = List.of(new CarrierOption("DHL_SIM", List.of("STANDARD_GROUND")));
        var plain = service.compare(request(opt, null, "2.5"), "u").quotes().get(0).breakdown();
        var withAddOns = service.compare(request(opt, List.of("INSURANCE", "SIGNATURE_REQUIRED", "FRAGILE_HANDLING"), "2.5"), "u")
                .quotes().get(0).breakdown();

        assertEquals(0, BigDecimal.ZERO.compareTo(plain.optionalServicesCost()));
        // 3.00 (min insurance) + 2.00 (signature) + 2.50 (fragile)
        assertEquals(0, new BigDecimal("7.50").compareTo(withAddOns.optionalServicesCost()));
        assertEquals(0, plain.totalPrice().add(withAddOns.optionalServicesCost()).compareTo(withAddOns.totalPrice()));
    }

    @Test
    void serviceNotOfferedByCarrier_throwsWithSpecMessage() {
        var ex = assertThrows(InvalidCarrierSelectionException.class, () ->
                service.compare(request(List.of(new CarrierOption("DHL_SIM", List.of("SAME_DAY"))), null, "2.5"), "u"));
        assertEquals(List.of("Service 'SAME_DAY' is not offered by carrier 'DHL_SIM'"), ex.getErrors());
        verify(sessions, never()).save(any());
    }

    @Test
    void unknownCarrier_isRejected() {
        assertThrows(InvalidCarrierSelectionException.class, () ->
                service.compare(request(List.of(new CarrierOption("FEDEX", List.of("X"))), null, "2.5"), "u"));
    }

    @Test
    void overweightServiceIsReportedAsUnavailable_notFailed() {
        QuoteCompareResponse r = service.compare(request(List.of(
                new CarrierOption("DHL_SIM", List.of("STANDARD_GROUND")),
                new CarrierOption("ARAMEX_SIM", List.of("SAME_DAY"))), null, "20"), "u");
        assertEquals(1, r.quotes().size());
        assertEquals(1, r.unavailableOptions().size());
        assertEquals("SAME_DAY", r.unavailableOptions().get(0).serviceCode());
    }

    @Test
    void unknownOptionalService_isRejected() {
        assertThrows(InvalidCarrierSelectionException.class, () ->
                service.compare(request(List.of(new CarrierOption("DHL_SIM", List.of("STANDARD_GROUND"))),
                        List.of("GIFT_WRAP"), "2.5"), "u"));
    }

    @Test
    void missingAddress_isRejected() {
        var req = new QuoteCompareRequest("nope", "a45", BigDecimal.TEN,
                List.of(new PackageRequest(BigDecimal.ONE, BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN)),
                List.of(new CarrierOption("DHL_SIM", List.of("STANDARD_GROUND"))), null);
        assertThrows(InvalidCarrierSelectionException.class, () -> service.compare(req, "u"));
    }
}
