package ir.gatewayhub.payment.transaction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByGatewayIdAndMerchantOrderId(Long gatewayId, String merchantOrderId);

    Optional<PaymentTransaction> findByPayTokenHash(String payTokenHash);
}
