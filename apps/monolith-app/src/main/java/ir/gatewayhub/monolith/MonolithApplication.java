package ir.gatewayhub.monolith;

import ir.gatewayhub.adapter.mock.MockProviderConfiguration;
import ir.gatewayhub.config.ConfigModuleConfiguration;
import ir.gatewayhub.payment.PaymentModuleConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import({PaymentModuleConfiguration.class, ConfigModuleConfiguration.class,
            MockProviderConfiguration.class, FlywayModulesConfiguration.class})
public class MonolithApplication {
    static void main(String[] args) {
        SpringApplication.run(MonolithApplication.class, args);
    }
}
