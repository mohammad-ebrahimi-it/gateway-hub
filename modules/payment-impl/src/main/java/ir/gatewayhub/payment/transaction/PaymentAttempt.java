package ir.gatewayhub.payment.transaction;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "payment_attempt")
public class PaymentAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id")
    private Long transactionId;

    private int seq;

    @Column(name = "provider_code")
    private String providerCode;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private AttemptStatus status;

    @Column(name = "provider_ref")
    private String providerRef;

    @Column(name = "failure_type")
    private String failureType;

    @Column(name = "duration_ms")
    private Long durationMs;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at")
    private Instant createdAt;

    protected PaymentAttempt () {

    }

    public static PaymentAttempt start(Long transactionId, int seq, String providerCode, Instant now) {
        PaymentAttempt attempt = new PaymentAttempt();

        attempt.transactionId = transactionId;
        attempt.seq = seq;
        attempt.providerCode = providerCode;
        attempt.status = AttemptStatus.STARTED;
        attempt.createdAt = now;

        return attempt;
    }

    public void succeed(String providerRef, Instant now) {
        this.status = AttemptStatus.SUCCEEDED;
        this.providerRef = providerRef;
        this.durationMs = Duration.between(createdAt, now).toMillis();
    }

    public void fail(String failureType, Instant now) {
        this.status = AttemptStatus.FAILED;
        this.failureType = failureType;
        this.durationMs = Duration.between(createdAt, now).toMillis();
    }

    public Long getTransactionId() {
        return transactionId;
    }

    public AttemptStatus getStatus() {
        return status;
    }

    public String getProviderRef() {
        return providerRef;
    }

    public Long getId() {
        return id;
    }

    public String getProviderCode() {
        return providerCode;
    }
}
