package ir.gatewayhub.config.api;

public record IntrospectionRequest(String token) {

    @Override
    public String toString() {
        return "IntrospectionRequest[token=***]";
    }
}
