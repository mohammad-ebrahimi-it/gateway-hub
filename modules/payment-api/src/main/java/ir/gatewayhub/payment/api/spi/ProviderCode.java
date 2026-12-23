package ir.gatewayhub.payment.api.spi;

public record ProviderCode(String value) {
    public ProviderCode {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("provider code must not be blank");
        }
    }
}