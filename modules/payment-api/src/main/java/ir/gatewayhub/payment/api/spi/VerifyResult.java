package ir.gatewayhub.payment.api.spi;

public record VerifyResult(Outcome outcome) {

    public enum Outcome {
        CONFIRMED, REJECTED
    }
}
