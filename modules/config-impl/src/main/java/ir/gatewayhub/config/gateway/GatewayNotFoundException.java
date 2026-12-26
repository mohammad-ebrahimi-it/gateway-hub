package ir.gatewayhub.config.gateway;

public class GatewayNotFoundException extends RuntimeException {
    public GatewayNotFoundException() {
        super("gateway not found");
    }
}
