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

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "callback_received_at")
    private Instant callbackReceivedAt;

    @Column(name = "provider_reported_status")
    private String providerReportedStatus;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "redirected_at")
    private Instant redirectedAt;

    @Column(name = "inquiry_count")
    private Integer inquiryCount;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "next_inquiry_at")
    private Instant nextInquiryAt;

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

    public Long getGatewayId() {
        return gatewayId;
    }

    public String getMerchantOrderId() {
        return merchantOrderId;
    }

    public String getCallbackUrl() {
        return callbackUrl;
    }

    public Instant getCallbackReceivedAt() {
        return callbackReceivedAt;
    }

    public String getProviderReportedStatus() {
        return providerReportedStatus;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Currency getCurrency() {
        return currency;
    }

    public Integer getInquiryCount() {
        return inquiryCount;
    }

    public Instant getNextInquiryAt() {
        return nextInquiryAt;
    }

    public void startRouting(Instant now) {
        requireStatus(PaymentStatus.CREATED);
        if (now.isAfter(expiresAt)) {
            throw new InvalidPaymentStateException("payment is expired");
        }
        status = PaymentStatus.ROUTING;
    }

    public void makeRedirected(Instant now) {
        requireStatus(PaymentStatus.ROUTING);
        status = PaymentStatus.REDIRECTED;
        redirectedAt = now;
    }

    public void markFailed() {
        requireStatus(PaymentStatus.ROUTING);
        status = PaymentStatus.FAILED;
    }

    public boolean receiveCallback(String reportedStatus, Instant now) {
        return switch (status) {
            case REDIRECTED -> acceptCallback(reportedStatus, now);
            case EXPIRED -> {
                if (callbackReceivedAt != null) {
                    yield false;
                }
                 if (redirectedAt == null) {
                     throw new InvalidPaymentStateException("callback is not expected in this state");
                 }

                 yield acceptCallback(reportedStatus, now);
            }
            case PENDING_VERIFY , VERIFIED , FAILED , REVERSED -> false;
            case CREATED, ROUTING ->
                throw new InvalidPaymentStateException("callback is not expected in this state");
        };
    }


    private void requireStatus(PaymentStatus expected) {
        if (status != expected) {
            throw new InvalidPaymentStateException("payment is " + status + ", expected " + expected);
        }
    }

    public boolean isReadyForVerify() {
        return switch (status) {
            case PENDING_VERIFY, VERIFIED, FAILED, REVERSED -> true;
            case CREATED, ROUTING, REDIRECTED, EXPIRED -> false;
        };
    }

    public boolean markVerified() {
        if (status == PaymentStatus.VERIFIED) {
            return false;
        }

        requireAwaitingVerifyResult();
        status = PaymentStatus.VERIFIED;
        nextInquiryAt = null;

        return true;
    }

    public boolean recordInquiryFailure(Instant now) {
        if (status != PaymentStatus.PENDING_VERIFY) {
            return false;
        }

        inquiryCount++;

        if (inquiryCount >= 4) {
            nextInquiryAt = null;
            return false;
        }

        Duration delay = switch (inquiryCount) {
            case 1 -> Duration.ofMinutes(2);
            case 2 -> Duration.ofMinutes(4);
            default -> Duration.ofMinutes(8);
        };

        nextInquiryAt = now.plus(delay);
        return true;
    }

    public boolean markVerificationRejected() {
        if (status == PaymentStatus.FAILED) {
            return false;
        }

        requireAwaitingVerifyResult();
        status = PaymentStatus.FAILED;
        nextInquiryAt = null;

        return true;
    }


    public boolean expire(Instant now, Duration verifyWindow) {
        boolean due = switch (status) {
            case CREATED, REDIRECTED -> now.isAfter(expiresAt);
            case PENDING_VERIFY -> now.isAfter(callbackReceivedAt.plus(verifyWindow));
            case ROUTING, VERIFIED, FAILED, REVERSED, EXPIRED -> false;
        };

        if (due) {
            status = PaymentStatus.EXPIRED;
            nextInquiryAt = null;
        }

        return due;
    }

    private boolean acceptCallback(String reportedStatus, Instant now) {
        status = PaymentStatus.PENDING_VERIFY;
        callbackReceivedAt = now;
        providerReportedStatus = reportedStatus;
        nextInquiryAt = now.plus(Duration.ofMinutes(1));
        inquiryCount = 0;

        return true;
    }

    private void requireAwaitingVerifyResult() {
        boolean expiredDuringVerify = status == PaymentStatus.EXPIRED && callbackReceivedAt != null;

        if (!expiredDuringVerify) {
            requireStatus(PaymentStatus.PENDING_VERIFY);
        }
    }
}
