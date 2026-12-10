package ir.gatewayhub.adapter.mock;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.ProviderCode;
import ir.gatewayhub.payment.api.spi.TokenRequest;
import ir.gatewayhub.payment.api.spi.TokenResult;

import java.net.URI;
import java.util.UUID;

public class MockPaymentProvider implements PaymentProvider {
    private final ProviderCode code;

    public MockPaymentProvider(ProviderCode code) {
        this.code = code;
    }

    @Override
    public ProviderCode code() {
        return code;
    }

    @Override
    public TokenResult requestToken(TokenRequest request) {
        String ref = UUID.randomUUID().toString();

        return new TokenResult(ref, URI.create("https://mock.test/pay/" + ref));
    }
}
