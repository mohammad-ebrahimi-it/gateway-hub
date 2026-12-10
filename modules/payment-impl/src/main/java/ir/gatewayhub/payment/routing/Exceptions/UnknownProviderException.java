package ir.gatewayhub.payment.routing.Exceptions;

public class UnknownProviderException extends RuntimeException{

    public UnknownProviderException(String code) {
        super("unknown provider: " + code);
    }
}
