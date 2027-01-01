package ir.gatewayhub.identity.session;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_token")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "family_id")
    private String familyId;

    @Column(name = "token_hash")
    private String tokenHash;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at")
    private Instant createdAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "expires_at")
    private Instant expiresAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "used_at")
    private Instant usedAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Version
    private Long version;

    protected RefreshToken() {
    }

    public static RefreshToken startSession(Long userId, String tokenHash,
                                            Instant now, Duration sessionTtl) {
        return create(userId, UUID.randomUUID().toString(), tokenHash, now, now.plus(sessionTtl));
    }

    public RefreshToken rotate(String newTokenHash, Instant now) {
        if (isUsed() || isRevoked() || isExpired(now)) {
            throw new IllegalStateException("Refresh token is not usable");
        }
        usedAt = now;

        return create(userId, familyId, newTokenHash, now, expiresAt);
    }

    private static RefreshToken create(Long userId, String familyId, String tokenHash,
                                       Instant now, Instant expiresAt) {
        RefreshToken token = new RefreshToken();

        token.userId = userId;
        token.familyId = familyId;
        token.tokenHash = tokenHash;
        token.createdAt = now;
        token.expiresAt = expiresAt;

        return token;
    }

    public void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public Long getId() {
        return id;
    }

    public String getFamilyId() {
        return familyId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Long getUserId() {
        return userId;
    }

    String getTokenHash() {
        return tokenHash;
    }
}
