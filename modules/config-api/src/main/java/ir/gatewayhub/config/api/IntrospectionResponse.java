package ir.gatewayhub.config.api;

public record IntrospectionResponse(boolean active, Long gatewayId, String defaultCurrency) {
}
