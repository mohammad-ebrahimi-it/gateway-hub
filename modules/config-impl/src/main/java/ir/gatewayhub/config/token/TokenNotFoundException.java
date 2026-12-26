package ir.gatewayhub.config.token;

public class TokenNotFoundException extends RuntimeException {
    public TokenNotFoundException() {
        super("token not found");
    }
}
