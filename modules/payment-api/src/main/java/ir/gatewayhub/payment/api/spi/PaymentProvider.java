package ir.gatewayhub.payment.api.spi;

public interface PaymentProvider {
    ProviderCode code();
    TokenResult requestToken(TokenRequest request);
    VerifyResult verify(VerifyRequest request);
}
