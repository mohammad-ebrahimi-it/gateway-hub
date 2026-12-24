package ir.gatewayhub.paymentapp;

import ir.gatewayhub.payment.routing.ProviderRegistry;
import ir.gatewayhub.payment.transaction.Currency;
import ir.gatewayhub.payment.transaction.PaymentStatus;
import ir.gatewayhub.payment.transaction.PaymentTransaction;
import ir.gatewayhub.payment.transaction.PaymentTransactionRepository;
import ir.gatewayhub.payment.transaction.services.PaymentStateService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
public class RoutingRecoveryTest {
    @Autowired
    PaymentStateService state;

    @Autowired
    PaymentTransactionRepository transactions;

    @Autowired
    ProviderRegistry providers;

    @Test
    void fails_payment_left_in_routing() {
        String token = UUID.randomUUID().toString();

        state.create(PaymentTransaction.create(1L, UUID.randomUUID().toString(),
                BigDecimal.valueOf(50_000), Currency.IRR, token, "https://shop.test/callback", Instant.now()));

        PaymentStateService.Started started = state.begin(token, providers.first());

        assertThat(state.recoverStuckRouting(started.transactionId(), started.attemptId())).isTrue();
        assertThat(state.recoverStuckRouting(started.transactionId(), started.attemptId())).isFalse();
        assertThat(transactions.findById(started.transactionId()).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.FAILED);

    }
}
