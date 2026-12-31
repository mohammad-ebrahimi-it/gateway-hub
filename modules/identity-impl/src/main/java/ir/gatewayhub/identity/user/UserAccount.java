package ir.gatewayhub.identity.user;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "user_app")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "merchant_id")
    private Long merchantId;

    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Role role;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UserStatus status;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at")
    private Instant createdAt;

    @Version
    private Long version;

    protected UserAccount() {}

    public static UserAccount merchantOwner(Long merchantId, String email,
                                            String passwordHash, Instant now) {
        UserAccount user = new UserAccount();

        user.merchantId = merchantId;
        user.email = email;
        user.passwordHash = passwordHash;
        user.role = Role.MERCHANT_OWNER;
        user.status = UserStatus.ACTIVE;
        user.createdAt = now;

        return user;
    }

    public Long getId() {
        return id;
    }

    public Role getRole() {
        return role;
    }

    public Long getMerchantId() {
        return merchantId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }
}
