package ir.gatewayhub.payment.routing;

import ir.gatewayhub.payment.transaction.Currency;
import ir.gatewayhub.payment.transaction.Exceptions.InvalidPaymentStateException;
import ir.gatewayhub.payment.transaction.PaymentStatus;
import ir.gatewayhub.payment.transaction.PaymentTransaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class PaymentTransactionVerifyTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
    @Test
    void confirmed_payment_becomes_verified_once() {
        PaymentTransaction transaction = pendingVerify();

        assertThat(transaction.markVerified()).isTrue();
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.VERIFIED);
        assertThat(transaction.markVerified()).isFalse();
    }

    @Test
    void rejected_payment_becomes_failed_once() {
        PaymentTransaction transaction = pendingVerify();

        assertThat(transaction.markVerificationRejected()).isTrue();
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(transaction.markVerificationRejected()).isFalse();
    }

    @Test
    void conflicting_result_is_an_error() {
        PaymentTransaction transaction = pendingVerify();
        transaction.markVerificationRejected();
        
        assertThatThrownBy(transaction::markVerified).isInstanceOf(InvalidPaymentStateException.class);
        assertThat(transaction.getStatus()).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void verify_is_not_ready_before_callback() {
        PaymentTransaction transaction = create();
        assertThat(transaction.isReadyForVerify()).isFalse();
        
        transaction.startRouting(NOW);
        transaction.makeRedirected(NOW);
        assertThat(transaction.isReadyForVerify()).isFalse();
        assertThatThrownBy(transaction::markVerified).isInstanceOf(InvalidPaymentStateException.class);
    }

    @Test
    void verify_is_ready_after_callback() {
        assertThat(pendingVerify().isReadyForVerify()).isTrue();
    }

    private static PaymentTransaction create() {
        return PaymentTransaction.create(1L, "order-1", new BigDecimal("10000"),
                Currency.IRR,"hash", "https://shop.test/callback", NOW);
    }

    public static PaymentTransaction pendingVerify() {
        PaymentTransaction transaction = create();
        transaction.startRouting(NOW);
        transaction.makeRedirected(NOW);
        transaction.receiveCallback("OK", NOW);

        return transaction;
    }
}
