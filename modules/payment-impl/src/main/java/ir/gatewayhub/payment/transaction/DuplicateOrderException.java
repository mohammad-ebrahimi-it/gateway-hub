package ir.gatewayhub.payment.transaction;

public class DuplicateOrderException extends RuntimeException{
    public DuplicateOrderException(String orderId) {
        super();
    }
}
