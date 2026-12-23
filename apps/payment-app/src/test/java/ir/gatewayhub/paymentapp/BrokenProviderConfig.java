package ir.gatewayhub.paymentapp;

import ir.gatewayhub.payment.api.spi.*;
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

            public VerifyResult verify(VerifyRequest request) {
                throw new IllegalStateException("broken provider");
            }
        };

        return new ProviderRegistry(List.of(broken));
    }
}

