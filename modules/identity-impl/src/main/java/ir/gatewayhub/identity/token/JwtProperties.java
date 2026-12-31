package ir.gatewayhub.identity.token;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

import java.time.Duration;

@ConfigurationProperties("identity.jwt")
public record JwtProperties(String issuer, Duration accessTtl, String keyId,
                            Resource privateKey, Resource publicKey) {
}
