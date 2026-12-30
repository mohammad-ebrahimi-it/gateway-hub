package ir.gatewayhub.config.token;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import ir.gatewayhub.config.gateway.Gateway;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "api_token")
public class ApiToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne (fetch = FetchType.EAGER, optional = false)
    @JoinColumn (name = "gateway_id")
    private Gateway gateway;

    @Column (name = "token_hash")
    private String tokenHash;


    @Column(name = "token_prefix")
    private String tokenPrefix;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "expires_at")
    private Instant expiresAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "revoked_at")
    private Instant revokedAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at")
    private Instant createdAt;

    protected ApiToken() {
    }

    public Long getId() {
        return id;
    }

    public String getTokenPrefix() {
        return tokenPrefix;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public static ApiToken issue(Gateway gateway, String tokenHash, String tokenPrefix,
                                 Instant expiresAt, Instant now) {
            ApiToken token = new ApiToken();

            token.gateway = gateway;
            token.tokenHash = tokenHash;
            token.tokenPrefix = tokenPrefix;
            token.expiresAt = expiresAt;
            token.createdAt = now;

            return token;
        }

    
    public void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }
    public boolean isUsable(Instant now) {
        boolean notRevoked = revokedAt == null;
        boolean notExpired = expiresAt == null || now.isBefore(expiresAt);

        return notRevoked && notExpired && gateway.isActive();
    }

    public Gateway getGateway() {
        return gateway;
    }

}