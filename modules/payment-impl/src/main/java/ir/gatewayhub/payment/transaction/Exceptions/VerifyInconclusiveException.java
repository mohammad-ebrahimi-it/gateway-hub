package ir.gatewayhub.payment.transaction.Exceptions;

public class VerifyInconclusiveException extends RuntimeException{
    public VerifyInconclusiveException(Throwable cause) {
        super("verification result is not known yet, retry later", cause);
    }
}
