package ir.gatewayhub.payment.api.spi;

import java.math.BigDecimal;

public record VerifyRequest(String reference, String providerRef, BigDecimal amountIrr) {
}
