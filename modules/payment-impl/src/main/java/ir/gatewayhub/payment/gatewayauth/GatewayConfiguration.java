package ir.gatewayhub.payment.gatewayauth;

import ir.gatewayhub.config.api.GatewayAuthenticator;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration
public class GatewayConfiguration {

    @Bean
    FilterRegistrationBean<GatewayAuthFilter> gatewayAuthFilter(GatewayAuthenticator authenticator) {
        FilterRegistrationBean<GatewayAuthFilter> registration =
                new FilterRegistrationBean<>(new GatewayAuthFilter(authenticator));

        registration.addUrlPatterns("/api/v1/payments/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);

        return registration;
    }
}
