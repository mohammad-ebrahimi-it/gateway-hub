package ir.gatewayhub.config.token;

import java.time.Instant;

public record TokenSummary(Long tokenId, String tokenPrefix,
                           Instant createdAt, Instant expiresAt, Instant revokedAt) {
}
