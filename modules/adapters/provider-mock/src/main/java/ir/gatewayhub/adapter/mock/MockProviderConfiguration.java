package ir.gatewayhub.adapter.mock;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.ProviderCode;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MockProviderConfiguration {

    @Bean
    PaymentProvider mockProviderA() {
        return new MockPaymentProvider(new ProviderCode("mock-a"));
    }

    @Bean
    PaymentProvider mockProviderB() {
        return new MockPaymentProvider(new ProviderCode("mock-b"));
    }
}
