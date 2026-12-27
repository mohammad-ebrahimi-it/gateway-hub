package ir.gatewayhub.payment.gatewayauth;

import ir.gatewayhub.config.api.AuthenticatedGateway;
import ir.gatewayhub.config.api.GatewayAuthenticator;
import ir.gatewayhub.config.api.IntrospectionRequest;
import ir.gatewayhub.config.api.IntrospectionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "payment.gateway-auth.mode", havingValue = "remote", matchIfMissing = true)
public class RemoteGatewayAuthenticator implements GatewayAuthenticator {

    private final RestClient client;

    public RemoteGatewayAuthenticator(@Value("${payment.config-service.url}") String url,
                                      @Value("${payment.config-service.internal-key}") String key) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(1))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(2));

        this.client = RestClient.builder()
                .baseUrl(url)
                .defaultHeader("X-Internal-Key", key)
                .requestFactory(factory)
                .build();
    }

    @Override
    public Optional<AuthenticatedGateway> authenticate(String rawToken) {
        IntrospectionResponse response;

        try {
            response = client.post()
                    .uri("/internal/v1/tokens/introspect")
                    .body(new IntrospectionRequest(rawToken))
                    .retrieve()
                    .body(IntrospectionResponse.class);
        } catch (RestClientException exception) {
            throw new GatewayAuthUnavailableException(exception);
        }

        if (response == null) {
            throw new GatewayAuthUnavailableException(null);
        }

        if (!response.active()) {
            return Optional.empty();
        }

        return Optional.of(new AuthenticatedGateway(response.gatewayId(), response.defaultCurrency()));
    }
}
