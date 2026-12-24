package ir.gatewayhub.payment.httplog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;


@Service
public class HttpLogRecorder {
    private static final Logger log = LoggerFactory.getLogger(HttpLogRecorder.class);
    private static final int MAX_BODY_LENGTH = 2000;

    private final HttpLogWriter writer;
    private final Clock clock;

    public HttpLogRecorder(HttpLogWriter writer, Clock clock) {
        this.writer = writer;
        this.clock = clock;
    }

    public <T> T record(ProviderCall call, String requestBody,
                        Supplier<T> action, Function<T, String> responseBody) {
        String callId = UUID.randomUUID().toString();
        save(call, callId, HttpLog.Phase.REQUEST, null, requestBody);
        Instant startAt = clock.instant();
        T result;

        try {
            result = action.get();
        } catch (RuntimeException exception) {
            save(call, callId, HttpLog.Phase.ERROR, elapsed(startAt),
                    exception.getClass().getSimpleName());
            throw exception;
        }

        save(call, callId, HttpLog.Phase.RESPONSE, elapsed(startAt), responseBody.apply(result));

        return result;
    }

    public void recordInbound(Long transactionId, String operation, String callId,
                              HttpLog.Phase phase, Long durationMs, String body, Integer httpStatus) {
        try {
            writer.write(HttpLog.inbound(transactionId, operation, callId, phase, httpStatus, durationMs,
                    truncate(SensitiveDataMasker.mask(body)), clock.instant()));
        } catch (RuntimeException exception) {
            log.error("could not write http_log, callId={}, phase={}", callId, phase, exception);
        }
    }

    private long elapsed(Instant startAt) {
        return Duration.between(startAt, clock.instant()).toMillis();
    }

    private void save(ProviderCall call, String callId, HttpLog.Phase phase, Long durationMs, String body) {
        try {
            writer.write(HttpLog.outbound(call, callId, phase, durationMs,
                    truncate(SensitiveDataMasker.mask(body)), clock.instant()));
        } catch (RuntimeException exception) {
            log.error("could not write http_log, callId={}, phase={}", callId, phase);
        }

    }

    private String truncate(String text) {
        if (text == null || text.length() <= MAX_BODY_LENGTH) {
            return text;
        }

        return text.substring(0, MAX_BODY_LENGTH);
    }
}
