package ir.gatewayhub.payment.transaction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {
    List<PaymentAttempt> findByTransactionIdOrderBySeq(Long transactionId);
}
