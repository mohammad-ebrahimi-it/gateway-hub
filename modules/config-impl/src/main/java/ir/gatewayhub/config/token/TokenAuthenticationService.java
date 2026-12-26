package ir.gatewayhub.config.token;

import ir.gatewayhub.config.api.AuthenticatedGateway;
import ir.gatewayhub.config.api.GatewayAuthenticator;
import ir.gatewayhub.config.gateway.Gateway;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

@Service
public class TokenAuthenticationService implements GatewayAuthenticator {

    private final ApiTokenRepository tokens;
    private final TokenGenerator generator;
    private final Clock clock;

    public TokenAuthenticationService(ApiTokenRepository tokens, TokenGenerator generator, Clock clock) {
        this.tokens = tokens;
        this.generator = generator;
        this.clock = clock;
    }


    @Override
    @Transactional(readOnly = true)
    public Optional<AuthenticatedGateway> authenticate(String rawToken) {

        if (rawToken == null || !rawToken.startsWith("gh_") || rawToken.length() > 100) {
            return Optional.empty();
        }

        Optional<ApiToken> found = tokens.findByTokenHash(generator.hash(rawToken));

        if (found.isEmpty() || !found.get().isUsable(clock.instant())) {
            return Optional.empty();
        }

        Gateway gateway = found.get().getGateway();

        return Optional.of(new AuthenticatedGateway(gateway.getId(), gateway.getDefaultCurrency().name()));
    }
}
