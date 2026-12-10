package ir.gatewayhub.payment.routing.web;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.ProviderCode;
import ir.gatewayhub.payment.api.spi.TokenRequest;
import ir.gatewayhub.payment.api.spi.TokenResult;
import ir.gatewayhub.payment.routing.ProviderRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URI;

@RestController
@RequestMapping("/api/v1/test-token")
public class TestTokenController {
    private final ProviderRegistry registry;

    public TestTokenController(ProviderRegistry registry) {
        this.registry = registry;
    }

    record Body(
            @NotNull String provider,
            @NotBlank String orderId,
            @NotNull @Positive BigDecimal amountIrr,
            @NotNull URI callbackUrl){}

    @PostMapping
    public TokenResult create(@Valid @RequestBody Body body) {
        PaymentProvider provider = registry.get(new ProviderCode(body.provider));

        TokenRequest tokenRequest = new TokenRequest(body.orderId, body.amountIrr, body.callbackUrl);

        return provider.requestToken(tokenRequest);
    }


}
