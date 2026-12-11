package ir.gatewayhub.payment.transaction;

public record CreatedPayment(String payToken, String payUrl, PaymentStatus status) {
}
