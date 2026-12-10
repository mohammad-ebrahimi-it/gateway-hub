package ir.gatewayhub.payment;

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.Clock;

@Configuration
@ComponentScan
@EntityScan
@EnableJpaRepositories
public class PaymentModuleConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
