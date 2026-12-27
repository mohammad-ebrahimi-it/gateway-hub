package ir.gatewayhub.paymentapp;

import ir.gatewayhub.config.api.AuthenticatedGateway;
import ir.gatewayhub.config.api.GatewayAuthenticator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@ConditionalOnProperty(name = "payment.gateway-auth.mode", havingValue = "stub")
public class StubGatewayAuthenticator implements GatewayAuthenticator {
    @Override
    public Optional<AuthenticatedGateway> authenticate(String token) {
        if (!token.startsWith("gh_test_")) {
            return Optional.empty();
        }

        Long id = Long.valueOf(token.substring("gh_test_".length()));
        return Optional.of(new AuthenticatedGateway(id, "IRT"));

    }
}
