package ir.gatewayhub.config.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "config.internal-api.enabled", havingValue = "true", matchIfMissing = true)
public class InternalSecurityConfiguration {

    @Bean
    FilterRegistrationBean<InternalKeyFilter> internalKeyFilter(
            @Value("${config.internal-key}") String key) {
        FilterRegistrationBean<InternalKeyFilter> registration = new FilterRegistrationBean<>(new InternalKeyFilter(key));

        registration.addUrlPatterns("/internal/*");

        return registration;
    }
}
