package ir.gatewayhub.payment.httplog;

public record ProviderCall(Long transactionId, Long attemptId, String providerCode, String operation) {
}
