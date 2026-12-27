package ir.gatewayhub.payment.gatewayauth;

public class GatewayAuthUnavailableException extends RuntimeException {
    public GatewayAuthUnavailableException(Throwable cause) {
        super("config service is unavailable", cause);
    }
}
