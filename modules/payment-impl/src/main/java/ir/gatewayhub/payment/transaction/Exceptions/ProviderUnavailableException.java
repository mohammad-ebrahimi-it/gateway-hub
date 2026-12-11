package ir.gatewayhub.payment.transaction.Exceptions;

public class ProviderUnavailableException extends RuntimeException {
    public ProviderUnavailableException(Throwable cause) {
        super("payment provider is unavailable", cause);
    }
}
