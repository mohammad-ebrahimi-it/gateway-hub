package ir.gatewayhub.payment.transaction.services;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.TokenResult;
import ir.gatewayhub.payment.transaction.*;
import ir.gatewayhub.payment.transaction.Exceptions.InvalidPaymentStateException;
import ir.gatewayhub.payment.transaction.Exceptions.PaymentNotFoundException;
import org.apache.commons.logging.Log;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

@Service
public class PaymentStateService {
    private final PaymentTransactionRepository transactions;
    private final PaymentAttemptRepository attempts;
    private final PaymentEventRepository events;
    private final Clock clock;

    public PaymentStateService(PaymentTransactionRepository transactions, PaymentAttemptRepository attempts, PaymentEventRepository events, Clock clock) {
        this.transactions = transactions;
        this.attempts = attempts;
        this.events = events;
        this.clock = clock;
    }

    public record Started(Long transactionId, Long attemptId, BigDecimal amountIrr) {}

    public record CallbackResult(String merchantOrderId, String callbackUrl, boolean changed) {}

    public record VerifyContext(Long transactionId, PaymentStatus status, String merchantOrderId,
                                BigDecimal amount, Currency currency, BigDecimal amountIrr,
                                String providerCode, String providerRef) {}

    public record VerifyOutcome(PaymentStatus status, boolean changed){}

    @Transactional
    public void create(PaymentTransaction transaction) {
        transactions.save(transaction);

        addEvent(transaction.getId(), null, PaymentEventType.PAYMENT_CREATED,
                null, transaction.getStatus(), null);
    }
    @Transactional
    public Started begin(String payTokenHash, PaymentProvider provider) {
        PaymentTransaction tx = transactions.findByPayTokenHash(payTokenHash)
                .orElseThrow(PaymentNotFoundException::new);

        PaymentStatus before = tx.getStatus();
        tx.startRouting(clock.instant());
        transactions.saveAndFlush(tx);

        var attempt = attempts.save(PaymentAttempt.start(
                tx.getId(), 1, provider.code().value(), clock.instant()
        ));

        addEvent(tx.getId(), attempt.getId(), PaymentEventType.ROUTING_STARTED,
                before, tx.getStatus(), null);

        return new Started(tx.getId(), attempt.getId(), tx.getAmountIrr());
    }

    @Transactional
    public void succeed(Long transactionId, Long attemptId, TokenResult result) {
        PaymentTransaction tx = transactions.findById(transactionId).orElseThrow();

        PaymentAttempt attempt = attempts.findById(attemptId).orElseThrow();
        attempt.succeed(result.providerRef(), clock.instant());

        PaymentStatus before = tx.getStatus();
        tx.makeRedirected(clock.instant());

        addEvent(transactionId, attemptId, PaymentEventType.REDIRECTED_TO_PROVIDER,
                before, tx.getStatus(), null);
    }

    @Transactional
    public void fail(Long transactionId, Long attemptId, String failureType) {
        PaymentTransaction tx = transactions.findById(transactionId).orElseThrow();
        PaymentAttempt attempt = attempts.findById(attemptId).orElseThrow();
        attempt.fail(failureType, clock.instant());

        PaymentStatus before = tx.getStatus();
        tx.markFailed();

        addEvent(transactionId, attemptId, PaymentEventType.ROUTING_FAILED,
                before, tx.getStatus(), failureType);
    }

    @Transactional
    public CallbackResult recordCallback(String payTokenHash, String reportedStatus) {
        PaymentTransaction transaction = transactions.findByPayTokenHash(payTokenHash)
                .orElseThrow(PaymentNotFoundException::new);

        PaymentStatus before = transaction.getStatus();
        boolean changed = transaction.receiveCallback(reportedStatus, clock.instant());

        if (changed) {
            addEvent(transaction.getId(), null, PaymentEventType.CALLBACK_RECEIVED,
                    before, transaction.getStatus(), reportedStatus);
        }

        return new CallbackResult(transaction.getMerchantOrderId(), transaction.getCallbackUrl(), changed);
    }

    @Transactional(readOnly = true)
    public VerifyContext prepareVerify(String payTokenHash, Long gatewayId) {
        PaymentTransaction transaction = transactions.findByPayTokenHash(payTokenHash)
                .filter(found -> Objects.equals(found.getGatewayId(), gatewayId))
                .orElseThrow(PaymentNotFoundException::new);

        if (!transaction.isReadyForVerify()) {
            throw new InvalidPaymentStateException("payment is not ready for verification");
        }

        PaymentAttempt attempt = attempts.findByTransactionIdOrderBySeq(transaction.getId()).stream()
                .filter(candidate -> candidate.getStatus() == AttemptStatus.SUCCEEDED)
                .reduce((first, second) -> second)
                .orElse(null);

        return new VerifyContext(
                transaction.getId(),
                transaction.getStatus(),
                transaction.getMerchantOrderId(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getAmountIrr(),
                attempt == null ? null : attempt.getProviderCode(),
                attempt == null ? null : attempt.getProviderRef()
        );
    }

    @Transactional
    public VerifyOutcome completeVerify(Long transactionId, boolean confirmed) {
        PaymentTransaction transaction = transactions.findById(transactionId).orElseThrow();

        PaymentStatus before = transaction.getStatus();
        boolean changed = confirmed ? transaction.markVerified() : transaction.markVerificationRejected();

        if (changed) {
            addEvent(transactionId, null,
                    confirmed ? PaymentEventType.VERIFY_CONFIRMED : PaymentEventType.VERIFY_REJECTED,
                    before, transaction.getStatus(), null);
        }
        return new VerifyOutcome(transaction.getStatus(), changed);
    }

    @Transactional
    public void recordVerifyInconclusive(Long transactionId, PaymentStatus status, String failureType) {
        addEvent(transactionId, null, PaymentEventType.VERIFY_INCONCLUSIVE, status, status, failureType);
    }

    private void addEvent(Long transactionId, Long attemptId, PaymentEventType eventType,
                          PaymentStatus from, PaymentStatus to, String detail) {
        events.save(PaymentEvent.of(transactionId,attemptId,eventType,from, to, detail, clock.instant()));
    }

    @Transactional
    public boolean expire(Long transactionId, Duration verifyWindow) {
        PaymentTransaction transaction = transactions.findById(transactionId).orElseThrow();

        PaymentStatus before = transaction.getStatus();

        if (!transaction.expire(clock.instant(), verifyWindow)) {
            return false;
        }

        addEvent(transactionId, null, PaymentEventType.PAYMENT_EXPIRED,
                before, transaction.getStatus(), null);
        return true;
    }

    @Transactional
    public boolean recoverStuckRouting(Long transactionId, Long attemptId) {
        PaymentAttempt attempt = attempts.findById(attemptId).orElseThrow();

        if (attempt.getStatus() != AttemptStatus.STARTED) {
            return false;
        }

        fail(transactionId, attemptId, "CRASH_RECOVERY");

        return true;
    }
}
