package ir.gatewayhub.payment.routing;

import ir.gatewayhub.payment.transaction.Currency;
import ir.gatewayhub.payment.transaction.Exceptions.InvalidPaymentStateException;
import ir.gatewayhub.payment.transaction.PaymentStatus;
import ir.gatewayhub.payment.transaction.PaymentTransaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;

public class PaymentTransactionCallbackTest {
    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

    @Test
    void first_callback_after_redirect_moves_to_pending_verify() {
        PaymentTransaction transaction = redirect();

        boolean changed = transaction.receiveCallback("OK", NOW.plusSeconds(60));

        assertThat(changed).isTrue();
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.PENDING_VERIFY);
        assertThat(transaction.getProviderReportedStatus()).isEqualTo("OK");
        assertThat(transaction.getCallbackReceivedAt()).isEqualTo(NOW.plusSeconds(60));

    }

    @Test
    void reported_callback_changes_and_keeps_first_report() {
        PaymentTransaction transaction = redirect();

        transaction.receiveCallback("OK", NOW.plusSeconds(60));

        boolean changed = transaction.receiveCallback("NOK", NOW.plusSeconds(120));

        assertThat(changed).isFalse();
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.PENDING_VERIFY);
        assertThat(transaction.getProviderReportedStatus()).isEqualTo("OK");
        assertThat(transaction.getCallbackReceivedAt()).isEqualTo(NOW.plusSeconds(60));
    }

    @Test
    void callback_on_failed_payment_is_ignored() {
        PaymentTransaction transaction = created();

        transaction.startRouting(NOW);
        transaction.markFailed();

        assertThat(transaction.receiveCallback("OK", NOW)).isFalse();
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void callback_before_user_was_redirected_is_rejected() {
        PaymentTransaction transaction = created();

        assertThatThrownBy(() -> transaction.receiveCallback("OK", NOW))
                .isInstanceOf(InvalidPaymentStateException.class);
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.CREATED);

    }

    private PaymentTransaction redirect() {
        PaymentTransaction transaction = created();

        transaction.startRouting(NOW);
        transaction.makeRedirected(NOW);

        return transaction;
    }

    private static PaymentTransaction created() {
        return PaymentTransaction.create(1L, "order-1", new BigDecimal(50000),
                Currency.IRR, "hash", "https://shop.test/callback", NOW);
    }
}
