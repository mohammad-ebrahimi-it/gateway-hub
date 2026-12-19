package ir.gatewayhub.payment.transaction;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.TokenResult;
import ir.gatewayhub.payment.transaction.Exceptions.PaymentNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;

@Service
public class PaymentStateService {
    private final PaymentTransactionRepository transactions;
    private final PaymentAttemptRepository attempts;
    private final Clock clock;

    public PaymentStateService(PaymentTransactionRepository transactions, PaymentAttemptRepository attempts, Clock clock) {
        this.transactions = transactions;
        this.attempts = attempts;
        this.clock = clock;
    }

    public record Started(Long transactionId, Long attemptId, BigDecimal amountIrr) {}

    public record CallbackResult(String merchantOrderId, String callbackUrl, boolean changed) {}

    @Transactional
    public Started begin(String payTokenHash, PaymentProvider provider) {
        PaymentTransaction tx = transactions.findByPayTokenHash(payTokenHash)
                .orElseThrow(PaymentNotFoundException::new);

        tx.startRouting(clock.instant());

        var attempt = attempts.save(PaymentAttempt.start(
                tx.getId(), 1, provider.code().value(), clock.instant()
        ));

        return new Started(tx.getId(), attempt.getId(), tx.getAmountIrr());
    }

    @Transactional
    public void succeed(Long transactionId, Long attemptId, TokenResult result) {
        PaymentTransaction tx = transactions.findById(transactionId).orElseThrow();

        PaymentAttempt attempt = attempts.findById(attemptId).orElseThrow();
        attempt.succeed(result.providerRef(), clock.instant());

        tx.makeRedirected();
    }

    @Transactional
    public void fail(Long transactionId, Long attemptId, String failureType) {
        PaymentTransaction tx = transactions.findById(transactionId).orElseThrow();
        PaymentAttempt attempt = attempts.findById(attemptId).orElseThrow();
        attempt.fail(failureType, clock.instant());
        tx.markFailed();
    }

    @Transactional
    public CallbackResult recordCallback(String payTokenHash, String reportedStatus) {
        PaymentTransaction transaction = transactions.findByPayTokenHash(payTokenHash)
                .orElseThrow(PaymentNotFoundException::new);

        boolean changed = transaction.receiveCallback(reportedStatus, clock.instant());

        return new CallbackResult(transaction.getMerchantOrderId(), transaction.getCallbackUrl(), changed);
    }

}
