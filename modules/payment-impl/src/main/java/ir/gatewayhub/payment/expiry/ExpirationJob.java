package ir.gatewayhub.payment.expiry;

import ir.gatewayhub.payment.transaction.PaymentStatus;
import ir.gatewayhub.payment.transaction.PaymentTransaction;
import ir.gatewayhub.payment.transaction.PaymentTransactionRepository;
import ir.gatewayhub.payment.transaction.services.PaymentStateService;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
@ConditionalOnProperty(name = "payment.expiry.enabled", havingValue = "true", matchIfMissing = true)
public class ExpirationJob {
    private static final Logger log = LoggerFactory.getLogger(ExpirationJob.class);

    private final PaymentTransactionRepository transactions;
    private final PaymentStateService state;
    private final Clock clock;
    private final Duration verifyWindow;

    public ExpirationJob(PaymentTransactionRepository transactions, PaymentStateService state, Clock clock,
                         @Value("${payment.expiry.verify-window:30m}") Duration verifyWindow) {
        this.transactions = transactions;
        this.state = state;
        this.clock = clock;
        this.verifyWindow = verifyWindow;
    }

    @Scheduled(fixedDelayString = "${payment.expiry.delay:1m}")
    @SchedulerLock(name = "paymentExpiry", lockAtLeastFor = "10s")
    public void expireDuePayments() {
        LockAssert.assertLocked();

        Instant now = clock.instant();

        List<PaymentTransaction> due = new ArrayList<>(transactions.findTop100ByStatusInAndExpiresAtBefore(
                List.of(PaymentStatus.CREATED, PaymentStatus.REDIRECTED), now
        ));

        due.addAll(transactions.findTop100ByStatusAndCallbackReceivedAtBefore(
                PaymentStatus.PENDING_VERIFY, now.minus(verifyWindow)
        ));

        int expiredCount = 0;
        for (PaymentTransaction transaction : due) {
            try {
                boolean isExpire = state.expire(transaction.getId(), verifyWindow);

                if (isExpire) {
                    expiredCount++;
                }

            } catch (RuntimeException exception) {
                log.warn("could not expire transaction {}", transaction.getId(), exception);
            }

            if (expiredCount > 0) {
                log.info("expired {} payments", expiredCount);
            }
        }
    }
}
