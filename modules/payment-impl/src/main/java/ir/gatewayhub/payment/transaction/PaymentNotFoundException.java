package ir.gatewayhub.payment.transaction;

public class PaymentNotFoundException extends RuntimeException {
    public PaymentNotFoundException() {
        super("payment not found");
    }
}
