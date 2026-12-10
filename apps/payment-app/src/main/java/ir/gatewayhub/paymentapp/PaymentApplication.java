package ir.gatewayhub.paymentapp;

import ir.gatewayhub.adapter.mock.MockPaymentProvider;
import ir.gatewayhub.adapter.mock.MockProviderConfiguration;
import ir.gatewayhub.payment.routing.PaymentModuleConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import({PaymentModuleConfiguration.class, MockProviderConfiguration.class})
public class PaymentApplication {
    public static void main(String[] args) {
        SpringApplication.run(PaymentApplication.class, args);
    }
}
