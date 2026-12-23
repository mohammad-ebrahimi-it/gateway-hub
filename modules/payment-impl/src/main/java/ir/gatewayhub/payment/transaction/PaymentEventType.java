package ir.gatewayhub.payment.transaction;

public enum PaymentEventType {
    PAYMENT_CREATED,
    ROUTING_STARTED,
    REDIRECTED_TO_PROVIDER,
    ROUTING_FAILED,
    CALLBACK_RECEIVED,
    VERIFY_CONFIRMED,
    VERIFY_REJECTED,
    VERIFY_INCONCLUSIVE,
}
