package ir.gatewayhub.payment.api.spi;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Objects;

public record TokenRequest(String orderId, BigDecimal amountIrr, URI callbackUrl) {
    public TokenRequest {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(amountIrr, "amountIrr");
        Objects.requireNonNull(callbackUrl, "callbackUrl");
        if (amountIrr.signum() <= 0) {
            throw new IllegalArgumentException("amountIrr must be positive");
        }

    }
}