package ir.gatewayhub.identity.merchant;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "merchant")
public class Merchant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at")
    private Instant createdAt;

    protected Merchant() {}

    public static Merchant create(String name, Instant now) {
        Merchant merchant = new Merchant();

        merchant.name = name;
        merchant.createdAt = now;

        return merchant;
    }

    public Long getId() {
        return id;
    }
}
