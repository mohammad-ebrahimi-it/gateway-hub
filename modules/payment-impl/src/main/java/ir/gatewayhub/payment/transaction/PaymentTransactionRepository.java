package ir.gatewayhub.payment.transaction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByGatewayIdAndMerchantOrderId(Long gatewayId, String merchantOrderId);

    Optional<PaymentTransaction> findByPayTokenHash(String payTokenHash);

    List<PaymentTransaction> findTop100ByStatusInAndExpiresAtBefore(
            Collection<PaymentStatus> statuses, Instant time
    );

    List<PaymentTransaction> findTop100ByStatusAndCallbackReceivedAtBefore(
            PaymentStatus status, Instant time
    );
}
