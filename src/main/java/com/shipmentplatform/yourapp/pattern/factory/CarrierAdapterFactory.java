package com.shipmentplatform.yourapp.pattern.factory;

import com.shipmentplatform.yourapp.carrier.exception.CarrierNotFoundException;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Factory: resolves a carrierCode to its CarrierAdapter. Spring injects every CarrierAdapter bean,
 * so adding a carrier means adding one @Component class - nothing here changes (Open/Closed).
 */
@Component
public class CarrierAdapterFactory {

    private final Map<String, CarrierAdapter> adapters;

    public CarrierAdapterFactory(List<CarrierAdapter> adapterBeans) {
        this.adapters = adapterBeans.stream().collect(Collectors.toUnmodifiableMap(
                a -> a.getCarrierCode().toUpperCase(Locale.ROOT), Function.identity()));
    }

    public CarrierAdapter getAdapter(String carrierCode) {
        CarrierAdapter a = carrierCode == null ? null : adapters.get(carrierCode.trim().toUpperCase(Locale.ROOT));
        if (a == null) throw new CarrierNotFoundException(carrierCode);
        return a;
    }

    public boolean supports(String carrierCode) {
        return carrierCode != null && adapters.containsKey(carrierCode.trim().toUpperCase(Locale.ROOT));
    }

    public Set<String> supportedCarrierCodes() { return adapters.keySet(); }
}
