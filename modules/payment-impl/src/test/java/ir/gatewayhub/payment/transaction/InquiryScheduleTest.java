package ir.gatewayhub.payment.transaction;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

public class InquiryScheduleTest {
    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");

    @Test
    void backs_off_and_then_gives_up() {
        PaymentTransaction transaction = pendingVerify();
        assertThat(transaction.getNextInquiryAt()).isEqualTo(after(1));

        assertThat(transaction.recordInquiryFailure(after(1))).isTrue();
        assertThat(transaction.getNextInquiryAt()).isEqualTo(after(3));

        assertThat(transaction.recordInquiryFailure(after(3))).isTrue();
        assertThat(transaction.getNextInquiryAt()).isEqualTo(after(7));

        assertThat(transaction.recordInquiryFailure(after(7))).isTrue();
        assertThat(transaction.getNextInquiryAt()).isEqualTo(after(15));

        assertThat(transaction.recordInquiryFailure(after(15))).isFalse();
        assertThat(transaction.getNextInquiryAt()).isNull();
        assertThat(transaction.getInquiryCount()).isEqualTo(4);
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.PENDING_VERIFY);
    }

    @Test
    void stops_after_final_status() {
        PaymentTransaction transaction = pendingVerify();

        transaction.markVerified();

        assertThat(transaction.getNextInquiryAt()).isNull();
        assertThat(transaction.recordInquiryFailure(after(1))).isFalse();
        assertThat(transaction.getInquiryCount()).isZero();
    }

    private static PaymentTransaction pendingVerify() {
        PaymentTransaction transaction = PaymentTransaction.create(1L, "order-1",
                BigDecimal.valueOf(50_000), Currency.IRR, "hash",
                "https://shop.test/callback", NOW);
        transaction.startRouting(NOW);
        transaction.makeRedirected(NOW);
        transaction.receiveCallback("OK", NOW);
        return transaction;
    }

    private static Instant after(int minutes) {
        return NOW.plus(Duration.ofMinutes(minutes));
    }
}
