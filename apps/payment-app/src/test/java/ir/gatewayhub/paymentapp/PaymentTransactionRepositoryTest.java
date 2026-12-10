package ir.gatewayhub.paymentapp;

import ir.gatewayhub.payment.transaction.PaymentTransaction;
import ir.gatewayhub.payment.transaction.Currency;
import ir.gatewayhub.payment.transaction.PaymentTransactionRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class PaymentTransactionRepositoryTest {
    @Autowired
    PaymentTransactionRepository repository;

    @Test
    void saves_and_finds_transaction() {
        var tx = PaymentTransaction.create(1L, "order-1", new BigDecimal("50000"),
                Currency.IRT, "a".repeat(64), "https://shop.test/callback", Instant.now());

        repository.saveAndFlush(tx);
        var found = repository.findByGatewayIdAndMerchantOrderId(1L, "order-1");
        assertThat(found).isPresent();
        assertThat(found.get().getAmountIrr()).isEqualByComparingTo("500000");

    }
}
