package ir.gatewayhub.adapter.mock;

import ir.gatewayhub.payment.api.spi.*;

import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MockPaymentProvider implements PaymentProvider {

    public enum VerifyBehavior {
        CONFIRM, REJECT, TIMEOUT
    }

    private final ProviderCode code;
    private final Map<String, VerifyBehavior> verifyScript = new ConcurrentHashMap<>();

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

    @Override
    public VerifyResult verify(VerifyRequest request) {
        VerifyBehavior behavior = verifyScript.getOrDefault(request.providerRef(), VerifyBehavior.CONFIRM);

        return switch (behavior) {
            case CONFIRM -> new VerifyResult(VerifyResult.Outcome.CONFIRMED);
            case REJECT -> new VerifyResult(VerifyResult.Outcome.REJECTED);
            case TIMEOUT -> throw new IllegalStateException("simulated provider timeout");
        };
    }

    public void scriptVerify(String providerRef, VerifyBehavior behavior) {
        verifyScript.put(providerRef, behavior);
    }
}
