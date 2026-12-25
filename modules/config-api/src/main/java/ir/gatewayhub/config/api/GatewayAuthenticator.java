package ir.gatewayhub.config.api;

import java.util.Optional;

public interface GatewayAuthenticator {
    Optional<AuthenticatedGateway> authenticate(String toke);
}