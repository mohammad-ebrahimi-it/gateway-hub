package ir.gatewayhub.payment.transaction;

import java.math.BigDecimal;

public record VerificationResult(String merchantOrderId, PaymentStatus status, BigDecimal amount,
                                 Currency currency, String providerRef, boolean alreadyProcessed) {}
