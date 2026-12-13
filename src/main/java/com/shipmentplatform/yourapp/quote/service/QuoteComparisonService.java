package com.shipmentplatform.yourapp.quote.service;

import com.shipmentplatform.yourapp.quote.dto.QuoteCompareRequest;
import com.shipmentplatform.yourapp.quote.dto.QuoteCompareRequest.CarrierOption;
import com.shipmentplatform.yourapp.quote.dto.QuoteCompareRequest.PackageRequest;
import com.shipmentplatform.yourapp.quote.dto.QuoteCompareResponse;
import com.shipmentplatform.yourapp.quote.dto.QuoteCompareResponse.*;
import com.shipmentplatform.yourapp.carrier.exception.InvalidCarrierSelectionException;
import com.shipmentplatform.yourapp.carrier.model.CarrierService;
import com.shipmentplatform.yourapp.address.model.*;
import com.shipmentplatform.yourapp.quote.model.*;
import com.shipmentplatform.yourapp.pattern.decorator.*;
import com.shipmentplatform.yourapp.pattern.factory.CarrierAdapter;
import com.shipmentplatform.yourapp.pattern.factory.CarrierAdapterFactory;
import com.shipmentplatform.yourapp.pattern.strategy.*;
import com.shipmentplatform.yourapp.address.repository.AddressRepository;
import com.shipmentplatform.yourapp.carrier.repository.CarrierServiceRepository;
import com.shipmentplatform.yourapp.quote.repository.QuoteSessionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Orchestrates POST /quotes/compare:
 *   validate -> Factory (adapter) -> Strategy (base price) -> Decorators (add-ons, Youssef) -> persist -> sort.
 */
@Service
public class QuoteComparisonService {

    private static final Set<String> SUPPORTED_ADD_ONS = Set.of(
            InsuranceDecorator.SERVICE_CODE, SignatureDecorator.SERVICE_CODE, FragileDecorator.SERVICE_CODE);

    private final CarrierServiceRepository carrierServiceRepository;
    private final AddressRepository addressRepository;
    private final CarrierAdapterFactory adapterFactory;
    private final RateDecoratorService rateDecoratorService;
    private final QuoteSessionRepository sessionRepository;

    public QuoteComparisonService(CarrierServiceRepository carrierServiceRepository,
                                  AddressRepository addressRepository,
                                  CarrierAdapterFactory adapterFactory,
                                  RateDecoratorService rateDecoratorService,
                                  QuoteSessionRepository sessionRepository) {
        this.carrierServiceRepository = carrierServiceRepository;
        this.addressRepository = addressRepository;
        this.adapterFactory = adapterFactory;
        this.rateDecoratorService = rateDecoratorService;
        this.sessionRepository = sessionRepository;
    }

    private record Resolved(CarrierService service, CarrierAdapter adapter) {}

    public QuoteCompareResponse compare(QuoteCompareRequest req, String username) {
        List<String> errors = new ArrayList<>();

        Address origin = addressRepository.findById(req.originAddressId()).orElse(null);
        if (origin == null) errors.add("Origin address '" + req.originAddressId() + "' not found");
        Address destination = addressRepository.findById(req.destinationAddressId()).orElse(null);
        if (destination == null) errors.add("Destination address '" + req.destinationAddressId() + "' not found");

        List<String> addOns = parseOptionalServices(req.optionalServices(), errors);
        List<Resolved> resolved = resolveOptions(req.carrierOptions(), errors);
        if (!errors.isEmpty()) throw new InvalidCarrierSelectionException(errors);

        BigDecimal totalWeight = req.packages().stream()
                .map(PackageRequest::weightKg).reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean sameCountry = norm(origin.getCountry()).equals(norm(destination.getCountry()));
        boolean sameCity = sameCountry && norm(origin.getCity()).equals(norm(destination.getCity()));

        QuoteSession session = new QuoteSession();
        session.setSessionId("qt_" + shortId());
        session.setCreatedBy(username);
        session.setOriginAddressId(req.originAddressId());
        session.setDestinationAddressId(req.destinationAddressId());
        session.setDistanceKm(req.distanceKm());
        session.setTotalPackages(req.packages().size());
        session.setTotalWeightKg(totalWeight);
        session.setOptionalServices(addOns);

        List<UnavailableOption> unavailable = new ArrayList<>();
        for (Resolved r : resolved) {
            CarrierService svc = r.service();
            if (totalWeight.compareTo(svc.getMaxWeightKg()) > 0) {
                unavailable.add(new UnavailableOption(svc.getCarrierCode(), svc.getServiceCode(),
                        "Total weight " + totalWeight.stripTrailingZeros().toPlainString()
                                + " kg exceeds service limit of " + svc.getMaxWeightKg().stripTrailingZeros().toPlainString() + " kg"));
                continue;
            }
            BigDecimal chargeable = req.packages().stream()
                    .map(p -> r.adapter().chargeableWeightKg(p.weightKg(), p.lengthCm(), p.widthCm(), p.heightCm()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            PricingContext ctx = new PricingContext(svc, chargeable, req.distanceKm(), sameCity, sameCountry);
            PricingResult base = r.adapter().selectPricingStrategy(svc, ctx).calculate(ctx);      // Strategy
            RateCalculator priced = rateDecoratorService.applyOptionalServices(                    // Decorator
                    base.baseCost(), base.weightAndDistanceCost(), addOns);

            Quote q = new Quote();
            q.setQuoteId("q_" + shortId());
            q.setCarrierCode(svc.getCarrierCode());
            q.setCarrierName(svc.getCarrierName());
            q.setServiceCode(svc.getServiceCode());
            q.setServiceName(svc.getServiceTier());
            q.setEstimatedDeliveryDays(svc.getEstimatedDeliveryDays());
            q.setBaseCost(priced.getBaseCost());
            q.setWeightAndDistanceCost(priced.getWeightAndDistanceCost());
            q.setOptionalServicesCost(priced.getOptionalServicesCost());
            q.setTotalPrice(priced.getTotalPrice());
            q.setCurrency(priced.getCurrency());
            session.getQuotes().add(q);
        }

        sessionRepository.save(session);

        List<QuoteResponse> quotes = session.getQuotes().stream()
                .sorted(Comparator.comparing(Quote::getTotalPrice))
                .map(this::toResponse).toList();
        return new QuoteCompareResponse(session.getSessionId(), session.getTotalPackages(),
                totalWeight, quotes, unavailable);
    }

    // ---- validation ----

    private List<Resolved> resolveOptions(List<CarrierOption> options, List<String> errors) {
        List<Resolved> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (CarrierOption opt : options) {
            List<CarrierService> catalog = carrierServiceRepository.findAllByCarrierCodeIgnoreCase(opt.carrierCode());
            boolean carrierActive = catalog.stream().anyMatch(CarrierService::isActive);
            if (!carrierActive) {
                errors.add("Carrier '" + opt.carrierCode() + "' is not registered or not active");
                continue;
            }
            String carrierCode = catalog.get(0).getCarrierCode();
            if (!adapterFactory.supports(carrierCode)) {
                errors.add("No adapter available for carrier '" + carrierCode + "'");
                continue;
            }
            CarrierAdapter adapter = adapterFactory.getAdapter(carrierCode);
            for (String code : opt.serviceCodes()) {
                if (!seen.add((carrierCode + "|" + code).toUpperCase())) continue; // ignore duplicates
                CarrierService svc = catalog.stream()
                        .filter(s -> s.isActive() && code.equalsIgnoreCase(s.getServiceCode()))
                        .findFirst().orElse(null);
                if (svc == null) {
                    errors.add("Service '" + code + "' is not offered by carrier '" + carrierCode + "'");
                } else {
                    out.add(new Resolved(svc, adapter));
                }
            }
        }
        return out;
    }

    private List<String> parseOptionalServices(List<String> codes, List<String> errors) {
        Set<String> clean = new LinkedHashSet<>();
        if (codes == null) return new ArrayList<>();
        for (String c : codes) {
            String n = norm(c);
            if (!SUPPORTED_ADD_ONS.contains(n)) errors.add("Unknown optional service '" + c + "'");
            else clean.add(n);
        }
        return new ArrayList<>(clean);
    }

    private QuoteResponse toResponse(Quote q) {
        return new QuoteResponse(q.getQuoteId(), q.getCarrierCode(), q.getCarrierName(),
                q.getServiceCode(), q.getServiceName(), q.getEstimatedDeliveryDays(),
                new Breakdown(q.getBaseCost(), q.getWeightAndDistanceCost(),
                        q.getOptionalServicesCost(), q.getTotalPrice(), q.getCurrency()));
    }

    private static String norm(String s) { return s == null ? "" : s.trim().toUpperCase(Locale.ROOT); }
    private static String shortId() { return UUID.randomUUID().toString().replace("-", "").substring(0, 8); }
}
