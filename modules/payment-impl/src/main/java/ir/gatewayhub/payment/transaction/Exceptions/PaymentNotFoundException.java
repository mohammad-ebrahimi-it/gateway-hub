package ir.gatewayhub.payment.transaction.Exceptions;

public class PaymentNotFoundException extends RuntimeException {
    public PaymentNotFoundException() {
        super("payment not found");
    }
}
