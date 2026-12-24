package ir.gatewayhub.payment.httplog;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Immutable
@Table(name = "http_log")
public class HttpLog {

    public enum Direction {OUTBOUND, INBOUND}

    public enum Phase {REQUEST, RESPONSE, ERROR}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id")
    private Long transactionId;

    @Column(name = "attempt_id")
    private Long attemptId;

    @Column(name = "call_id")
    private String callId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Direction direction;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Phase phase;

    private String operation;

    @Column(name = "provider_code")
    private String providerCode;

    @Column(name = "duration_ms")
    private Long durationMs;

    private String body;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at")
    private Instant createdAt;

    protected HttpLog() {
    }

    public static HttpLog outbound(ProviderCall call, String callId, Phase phase,
                                   Long durationMs, String body, Instant now) {
        HttpLog log = new HttpLog();

        log.transactionId = call.transactionId();
        log.attemptId = call.attemptId();
        log.providerCode = call.providerCode();
        log.operation = call.operation();
        log.callId = callId;
        log.direction = Direction.OUTBOUND;
        log.phase = phase;
        log.durationMs = durationMs;
        log.body = body;
        log.createdAt = now;

        return log;
    }

    public Phase getPhase() {
        return phase;
    }

    public String getBody() {
        return body;
    }
}
