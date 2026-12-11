package ir.gatewayhub.payment.routing.web.dto;

import ir.gatewayhub.payment.transaction.Currency;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;

public record CreatePaymentRequest(
        @NotBlank @Size(max = 64) String orderId,
        @NotNull @Positive @Digits(integer = 18, fraction = 0) BigDecimal amount,
        @NotNull Currency currency,
        @NotBlank @Size(max = 2048) @URL(regexp = "^https?://.*") String callbackUrl) {
}

