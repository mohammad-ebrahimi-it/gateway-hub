package ir.gatewayhub.payment.transaction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {
    List<PaymentAttempt> findByTransactionIdOrderBySeq(Long transactionId);

    List<PaymentAttempt> findTop100ByStatusAndCreatedAtBefore(AttemptStatus status, Instant time);
}
