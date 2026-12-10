package ir.gatewayhub.payment.transaction;

public enum PaymentStatus {
    CREATED, ROUTING, REDIRECTED, PENDING_VERIFY, VERIFIED, FAILED, REVERSED, EXPIRED
}
