package ir.gatewayhub.payment.transaction;

import ir.gatewayhub.payment.transaction.Exceptions.InvalidPaymentStateException;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "payment_transaction")
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "gateway_id")
    private Long gatewayId;

    @Column(name = "merchant_order_id")
    private String merchantOrderId;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Currency currency;

    @Column(name = "amount_irr")
    private BigDecimal amountIrr;

    @Column(name = "pay_token_hash")
    private String payTokenHash;

    @Column(name = "callback_url")
    private String callbackUrl;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private PaymentStatus status;

    @Column(name = "switch_count")
    private int switchCount;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "expires_at")
    private Instant expiresAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at")
    private Instant createdAt;

    @Version
    private long version;

    public PaymentTransaction() {

    }

    public static PaymentTransaction create(Long gatewayId, String merchantOrderId,
                                            BigDecimal amount, Currency currency,
                                            String payTokenHash, String callbackUrl, Instant now) {
        PaymentTransaction paymentTransaction = new PaymentTransaction();

        paymentTransaction.gatewayId = gatewayId;
        paymentTransaction.merchantOrderId = merchantOrderId;
        paymentTransaction.amount = amount;
        paymentTransaction.currency = currency;
        paymentTransaction.amountIrr = currency == Currency.IRT ? amount.multiply(BigDecimal.TEN) : amount;
        paymentTransaction.payTokenHash = payTokenHash;
        paymentTransaction.callbackUrl = callbackUrl;
        paymentTransaction.status = PaymentStatus.CREATED;
        paymentTransaction.createdAt = now;
        paymentTransaction.expiresAt = now.plus(Duration.ofMinutes(15));

        return paymentTransaction;
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getAmountIrr() {
        return amountIrr;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void startRouting(Instant now) {
        requireStatus(PaymentStatus.CREATED);
        if (now.isAfter(expiresAt)) {
            throw new InvalidPaymentStateException("payment is expired");
        }
        status = PaymentStatus.ROUTING;
    }

    public void makeRedirected() {
        requireStatus(PaymentStatus.ROUTING);
        status = PaymentStatus.REDIRECTED;
    }

    public void markFailed() {
        requireStatus(PaymentStatus.ROUTING);
        status = PaymentStatus.FAILED;
    }


    private void requireStatus(PaymentStatus expected) {
        if (status != expected) {
            throw new InvalidPaymentStateException("payment is " + status + ", expected " + expected);
        }
    }
}
