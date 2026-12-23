package ir.gatewayhub.payment.routing.web.dto;

import ir.gatewayhub.payment.transaction.Currency;
import ir.gatewayhub.payment.transaction.PaymentStatus;

import java.math.BigDecimal;

public record VerifyPaymentResponse(String orderId, PaymentStatus status, BigDecimal amount,
                                    Currency currency, String providerRef, boolean alreadyProcessed) {
}
