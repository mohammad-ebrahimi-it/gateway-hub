package ir.gatewayhub.paymentapp;

import ir.gatewayhub.payment.routing.ProviderRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupReport implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupReport.class);
    private final ProviderRegistry registry;

    StartupReport (ProviderRegistry registry){
        this.registry = registry;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Registered providers: {}", registry.codes());
    }
}
