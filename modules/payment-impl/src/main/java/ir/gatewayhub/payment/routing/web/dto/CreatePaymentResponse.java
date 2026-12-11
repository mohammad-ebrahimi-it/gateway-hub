package ir.gatewayhub.payment.routing.web.dto;

import ir.gatewayhub.payment.transaction.CreatedPayment;
import ir.gatewayhub.payment.transaction.PaymentStatus;

public record CreatePaymentResponse(String payToken, String payUrl, PaymentStatus status) {

    public static CreatePaymentResponse from(CreatedPayment payment) {
        return new CreatePaymentResponse(payment.payToken(), payment.payUrl(), payment.status());
    }
}