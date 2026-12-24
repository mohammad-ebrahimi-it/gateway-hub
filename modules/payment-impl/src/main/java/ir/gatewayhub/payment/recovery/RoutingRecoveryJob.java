package ir.gatewayhub.payment.recovery;

import ir.gatewayhub.payment.transaction.AttemptStatus;
import ir.gatewayhub.payment.transaction.PaymentAttempt;
import ir.gatewayhub.payment.transaction.PaymentAttemptRepository;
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
import java.util.List;

@Component
@ConditionalOnProperty(name = "payment.recovery.enabled", havingValue = "true", matchIfMissing = true)
public class RoutingRecoveryJob {
    private static final Logger log = LoggerFactory.getLogger(RoutingRecoveryJob.class);

    private final PaymentAttemptRepository attempts;
    private final PaymentStateService state;
    private final Clock clock;
    private final Duration stuckAfter;


    public RoutingRecoveryJob(PaymentAttemptRepository attempts, PaymentStateService state, Clock clock,
                              @Value("${payment.recovery.stuck-after:5m}") Duration stuckAfter) {
        this.attempts = attempts;
        this.state = state;
        this.clock = clock;
        this.stuckAfter = stuckAfter;
    }

    @Scheduled(fixedDelayString = "${payment.recovery.delay:1m}")
    @SchedulerLock(name = "routingRecovery", lockAtMostFor = "5m", lockAtLeastFor = "10s")
    private void recoveryStuckPayments() {
        LockAssert.assertLocked();

        List<PaymentAttempt> stuck = attempts.findTop100ByStatusAndCreatedAtBefore(
                AttemptStatus.STARTED, clock.instant().minus(stuckAfter)
        );

        for (PaymentAttempt attempt : stuck) {
            try {
                if (state.recoverStuckRouting(attempt.getTransactionId(), attempt.getId())) {
                    log.warn("recovery stuck payment {}", attempt.getTransactionId());
                }
            } catch (RuntimeException exception) {
                log.warn("could not recover transaction {}", attempt.getTransactionId(), exception);
            }
        }

    }
}
