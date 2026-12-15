package ir.gatewayhub.paymentapp;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.ProviderCode;
import ir.gatewayhub.payment.api.spi.TokenRequest;
import ir.gatewayhub.payment.api.spi.TokenResult;
import ir.gatewayhub.payment.routing.ProviderRegistry;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.util.List;

@TestConfiguration
public class BrokenProviderConfig {
    @Bean
    @Primary
    ProviderRegistry brokenRegistry() {
        PaymentProvider broken = new PaymentProvider() {
            public ProviderCode code() {
                return new ProviderCode("broken");
            }

            public TokenResult requestToken(TokenRequest request) {
                throw new IllegalStateException("down");
            }
        };

        return new ProviderRegistry(List.of(broken));
    }
}

