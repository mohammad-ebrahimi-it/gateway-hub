package ir.gatewayhub.payment.transaction.Exceptions;

public class DuplicateOrderException extends RuntimeException{
    public DuplicateOrderException(String orderId) {
        super();
    }
}
