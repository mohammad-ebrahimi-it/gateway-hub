package ir.gatewayhub.payment.transaction;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

public class PaymentLateVerifyTest {
    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");

    @Test
    void accepts_provider_result_after_expiry() {
        PaymentTransaction transaction = PaymentTransaction.create(1L, "order-1",
                BigDecimal.valueOf(50_000), Currency.IRR, "hash",
                "https://shop.test/callback", NOW);

        transaction.startRouting(NOW);
        transaction.makeRedirected(NOW);
        transaction.receiveCallback("OK", NOW);

        assertThat(transaction.expire(NOW.plus(Duration.ofMinutes(31)), Duration.ofMinutes(30))).isTrue();

        assertThat(transaction.markVerified()).isTrue();
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.VERIFIED);
    }

    @Test
    void records_rejection_after_expiry() {
        PaymentTransaction transaction = PaymentTransaction.create(1L, "order-2",
                BigDecimal.valueOf(50_000), Currency.IRR, "hash",
                "https://shop.test/callback", NOW);

        transaction.startRouting(NOW);
        transaction.makeRedirected(NOW);
        transaction.receiveCallback("OK", NOW);
        transaction.expire(NOW.plus(Duration.ofMinutes(31)), Duration.ofMinutes(30));

        assertThat(transaction.markVerificationRejected()).isTrue();
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.FAILED);
    }
}
