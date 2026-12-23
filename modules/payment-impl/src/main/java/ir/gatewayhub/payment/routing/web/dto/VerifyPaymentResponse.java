package ir.gatewayhub.payment.routing.web.dto;

import ir.gatewayhub.payment.transaction.Currency;
import ir.gatewayhub.payment.transaction.PaymentStatus;
import ir.gatewayhub.payment.transaction.VerificationResult;

import java.math.BigDecimal;

public record VerifyPaymentResponse(String orderId, PaymentStatus status, BigDecimal amount,
                                    Currency currency, String providerRef, boolean alreadyProcessed) {
    public static VerifyPaymentResponse from(VerificationResult result) {
        return new VerifyPaymentResponse(result.merchantOrderId(), result.status(), result.amount(), result.currency()
                , result.providerRef(), result.alreadyProcessed());
    }
}
