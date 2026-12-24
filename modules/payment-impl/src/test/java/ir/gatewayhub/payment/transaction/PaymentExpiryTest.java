package ir.gatewayhub.payment.transaction;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

public class PaymentExpiryTest {
    private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");

    @Test
    void expires_only_after_deadline() {
        PaymentTransaction transaction = PaymentTransaction.create(1L, "order-1",
                BigDecimal.valueOf(50_000), Currency.IRR, "hash",
                "https://shop.test/callback", NOW);

        Duration window = Duration.ofMinutes(30);

        assertThat(transaction.expire(NOW.plus(Duration.ofMinutes(14)), window)).isFalse();
        assertThat(transaction.expire(NOW.plus(Duration.ofMinutes(16)), window)).isTrue();
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.EXPIRED);
    }
}
