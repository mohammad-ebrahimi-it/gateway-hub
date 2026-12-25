package ir.gatewayhub.config.gateway;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "gateway")
public class Gateway {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String domain;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "default_currency")
    private Currency defaultCurrency;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private GatewayStatus status;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at")
    private Instant createdAt;

    @Version
    private long version;

    protected Gateway() {
    }

    public static Gateway create(String name, String domain, Currency defaultCurrency, Instant now) {
        Gateway gateway = new Gateway();
        gateway.name = name;
        gateway.domain = domain;
        gateway.defaultCurrency = defaultCurrency;
        gateway.status = GatewayStatus.ACTIVE;
        gateway.createdAt = now;
        return gateway;
    }

    public void disable() {
        status = GatewayStatus.DISABLED;
    }

    public boolean isActive() {
        return status == GatewayStatus.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public Currency getDefaultCurrency() {
        return defaultCurrency;
    }
}
