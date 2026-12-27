package ir.gatewayhub.config.web;

import ir.gatewayhub.config.api.GatewayAuthenticator;
import ir.gatewayhub.config.api.IntrospectionRequest;
import ir.gatewayhub.config.api.IntrospectionResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "config.internal-api.enabled", havingValue = "true", matchIfMissing = true)
public class TokenIntrospectionController {

    private final GatewayAuthenticator authenticator;

    public TokenIntrospectionController(GatewayAuthenticator authenticator) {
        this.authenticator = authenticator;
    }

    @PostMapping("/internal/v1/tokens/introspect")
    public IntrospectionResponse introspection(@RequestBody IntrospectionRequest request) {
        return authenticator.authenticate(request.token())
                .map(found -> new IntrospectionResponse(true, found.gatewayId(), found.defaultCurrency()))
                .orElse(new IntrospectionResponse(false, null, null));
    }
}
