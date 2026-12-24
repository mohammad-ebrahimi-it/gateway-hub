package ir.gatewayhub.payment.httplog;

import ir.gatewayhub.payment.transaction.PayTokenGenerator;
import ir.gatewayhub.payment.transaction.PaymentTransaction;
import ir.gatewayhub.payment.transaction.PaymentTransactionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class InboundHttpLogFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(InboundHttpLogFilter.class);
    private static final Pattern CALLBACK = Pattern.compile("^/callback/([^/]+)$");
    private static final Pattern VERIFY = Pattern.compile("^/api/v1/payments/([^/]+)/verify$");


    private final HttpLogRecorder recorder;
    private final PaymentTransactionRepository transactions;
    private final PayTokenGenerator tokens;
    private final Clock clock;

    public InboundHttpLogFilter(HttpLogRecorder recorder, PaymentTransactionRepository transactions, PayTokenGenerator tokens, Clock clock) {
        this.recorder = recorder;
        this.transactions = transactions;
        this.tokens = tokens;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());

        String operation = "CALLBACK";

        Matcher matcher = CALLBACK.matcher(path);
        if (!matcher.matches()) {
            operation = "VERIFY";
            matcher = VERIFY.matcher(path);
            if (!matcher.matches()) {
                filterChain.doFilter(request, response);
                return;
            }
        }

        Long transactionId = findTransactionId(matcher.group(1));
        String callId = UUID.randomUUID().toString();
        recorder.recordInbound(transactionId, operation, callId, HttpLog.Phase.REQUEST,
                null, describe(request), null);

        Instant startedAt = clock.instant();
        HttpLog.Phase phase = HttpLog.Phase.ERROR;
        
        try {
            filterChain.doFilter(request, response);
            phase = HttpLog.Phase.RESPONSE;
        } finally {
            String body = phase == HttpLog.Phase.RESPONSE
                    ? "status=" + response.getStatus()
                    : "unhandled exception";
            recorder.recordInbound(transactionId, operation, callId, phase,
                    Duration.between(startedAt, clock.instant()).toMillis(), body, response.getStatus());
        }

    }

    private String describe(HttpServletRequest request) {
        StringBuilder text = new StringBuilder("method=").append(request.getMethod());

        String gatewayId = request.getHeader("X-Gateway-Id");
        if (gatewayId != null) {
            text.append(", gatewayId=").append(gatewayId);
        }

        for (Map.Entry<String, String[]> parameter : request.getParameterMap().entrySet()) {
            text.append(", ").append(parameter.getKey())
                    .append("=").append(Arrays.toString(parameter.getValue()));
        }

        return text.toString();
    }

    private Long findTransactionId(String payToken) {

        try {
            return transactions.findByPayTokenHash(tokens.hash(payToken))
                    .map(PaymentTransaction::getId)
                    .orElseThrow();
        } catch (RuntimeException exception) {
            log.warn("could not resolve transaction for inbound log", exception);
            return  null;
        }
    }
}
