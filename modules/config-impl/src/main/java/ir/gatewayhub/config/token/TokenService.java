package ir.gatewayhub.config.token;

import ir.gatewayhub.config.gateway.Gateway;
import ir.gatewayhub.config.gateway.GatewayNotFoundException;
import ir.gatewayhub.config.gateway.GatewayRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

@Service
public class TokenService {
    private final GatewayRepository gateways;
    private final ApiTokenRepository tokens;
    private final TokenGenerator generator;
    private final Clock clock;

    public TokenService(GatewayRepository gateways, ApiTokenRepository tokens, TokenGenerator generator, Clock clock) {
        this.gateways = gateways;
        this.tokens = tokens;
        this.generator = generator;
        this.clock = clock;
    }

    @Transactional
    public IssuedToken issue(Long gatewayId) {
        Gateway gateway = gateways.findById(gatewayId)
                .orElseThrow(GatewayNotFoundException::new);

        String raw = generator.newToken();

        String prefix = raw.substring(0, 10);

        ApiToken token = tokens.save(
                ApiToken.issue(gateway, generator.hash(raw), prefix, null, clock.instant())
        );

        return new IssuedToken(token.getId(), raw, prefix);
    }

    @Transactional
    public void revoke(Long gatewayId, Long tokenId) {
        ApiToken token = tokens.findByIdAndGatewayId(tokenId, gatewayId)
                .orElseThrow(TokenNotFoundException::new);

        token.revoke(clock.instant());
    }

    public List<TokenSummary> list(Long gatewayId) {
        if (!gateways.existsById(gatewayId)) {
            throw new GatewayNotFoundException();
        }

        List<TokenSummary> result = new ArrayList<>();
        for (ApiToken token: tokens.findAllByGatewayIdOrderByCreatedAtDesc(gatewayId)) {
            result.add(new TokenSummary(token.getId(),
                    token.getTokenPrefix(),
                    token.getCreatedAt(),
                    token.getExpiresAt(),
                    token.getRevokedAt()));
        }

        return result;
    }
}
