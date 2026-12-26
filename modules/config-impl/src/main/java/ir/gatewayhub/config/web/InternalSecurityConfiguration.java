package ir.gatewayhub.config.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InternalSecurityConfiguration {

    @Bean
    FilterRegistrationBean<InternalKeyFilter> internalKeyFilter(
            @Value("${config.internal-key}") String key) {
        FilterRegistrationBean<InternalKeyFilter> registration = new FilterRegistrationBean<>(new InternalKeyFilter(key));

        registration.addUrlPatterns("/internal/*");

        return registration;
    }
}
