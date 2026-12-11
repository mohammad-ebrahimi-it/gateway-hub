package ir.gatewayhub.payment.routing;


import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.ProviderCode;
import ir.gatewayhub.payment.routing.Exceptions.UnknownProviderException;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ProviderRegistry {
    private final Map<ProviderCode, PaymentProvider> providers;

    public ProviderRegistry (List<PaymentProvider> providers) {
        this.providers = providers.stream()
                .collect(Collectors.toUnmodifiableMap(PaymentProvider::code, Function.identity()));
    }

    public PaymentProvider get(ProviderCode code) {
        PaymentProvider provider = providers.get(code);

        if (provider == null) {
            throw new UnknownProviderException("unknown provider: " + code.value());
        }

        return provider;
    }

    public Set<ProviderCode> codes() {
        return this.providers.keySet();
    }

    public PaymentProvider first() {
        return this.providers.values().stream()
                .min(Comparator.comparing(p -> p.code().value()))
                .orElseThrow(() -> new IllegalStateException("no provider registered"));
    }
}