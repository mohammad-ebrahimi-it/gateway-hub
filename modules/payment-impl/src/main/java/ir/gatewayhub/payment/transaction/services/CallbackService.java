package ir.gatewayhub.payment.transaction.services;

import ir.gatewayhub.payment.transaction.PayTokenGenerator;
import ir.gatewayhub.payment.transaction.PaymentStateService;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Service
public class CallbackService {
    private static final int MAX_REPORTED_STATUS_LENGTH = 64;

    private final PaymentStateService state;
    private final PayTokenGenerator tokens;

    public CallbackService(PaymentStateService state, PayTokenGenerator tokens) {
        this.state = state;
        this.tokens = tokens;
    }

    public URI handleCallback(String payToken, String reportedStatus) {
        String hashToken = tokens.hash(payToken);
        String cleanStatus = sanitize(reportedStatus);
        PaymentStateService.CallbackResult result;

        try {
            result = state.recordCallback(hashToken, cleanStatus);
        } catch (OptimisticLockingFailureException lostRace) {
            result = state.recordCallback(hashToken, cleanStatus);
        }

        return merchantRedirect(result, payToken);
    }

    private URI merchantRedirect(PaymentStateService.CallbackResult result, String payToken) {
        return UriComponentsBuilder.fromUriString(result.callbackUrl())
                .queryParam("payToken", "{payToken}")
                .queryParam("orderId", "{orderId}")
                .encode()
                .buildAndExpand(payToken, result.merchantOrderId())
                .toUri();
    }

    private String sanitize(String raw) {
        if (raw == null) {
            return null;
        }

        String cleaned = raw.replaceAll("\\p{Cntrl}", "");

        return cleaned.length() > MAX_REPORTED_STATUS_LENGTH
                ? cleaned.substring(0, MAX_REPORTED_STATUS_LENGTH)
                : cleaned;
    }
}
